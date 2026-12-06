//! Magisk-style su-request broker.
//!
//! When an app that has no app profile yet calls `su`, the kernel sucompat hook
//! routes the exec to ksud (as root, with a sanitized environment and the env
//! var `KSU_SU_REQUEST=<uid>` set) instead of handing out a shell. That ksud
//! process is the *request client*: it connects to a persistent root daemon,
//! which launches the manager's popup and relays the user's Allow/Deny decision
//! back. On Allow the client re-execs `/system/bin/su`; by then the manager has
//! granted the app an app profile, so the kernel takes the normal path and the
//! shell starts with root. On Deny (or timeout) the client exits without ever
//! running the caller's shell.
//!
//! Three roles share one Unix socket under the working dir:
//!   * `ksud sudaemon`            - the listener (started at boot)
//!   * request client             - `root_shell()` when `KSU_SU_REQUEST` is set
//!   * `ksud su-reply --id ..`    - run by the manager to deliver the decision
//!
//! All three run as root in the KernelSU domain, so there is no cross-domain
//! SELinux socket problem to solve.

use crate::{defs, utils};
use anyhow::{Context, Result, bail};
use log::{error, info, warn};
use std::collections::HashMap;
use std::fs::{File, OpenOptions};
use std::io::{self, BufRead, BufReader, ErrorKind, Write};
use std::os::fd::AsRawFd;
use std::os::unix::fs::{OpenOptionsExt, PermissionsExt};
use std::os::unix::net::{UnixListener, UnixStream};
use std::os::unix::process::CommandExt;
use std::path::Path;
use std::process::{Command, Stdio};
use std::sync::atomic::{AtomicU64, Ordering};
use std::sync::mpsc::{Sender, channel};
use std::sync::{Arc, Mutex, OnceLock};
use std::time::Duration;

/// Standard Android PATH used when launching `cmd`/`am` or re-execing `su`
/// from a sanitized kernel environment where `PATH` was stripped.
pub const ANDROID_ENV_PATH: &str = concat!(
    "/product/bin:/apex/com.android.runtime/bin:/apex/com.android.art/bin:",
    "/system_ext/bin:/system/bin:/system/xbin:/odm/bin:/vendor/bin:/vendor/xbin:/sbin"
);

/// Filesystem socket, root-only directory.
fn socket_path() -> String {
    format!("{}su_daemon.sock", defs::WORKING_DIR)
}

/// How long the daemon waits for the user before defaulting to deny.
const DECISION_TIMEOUT: Duration = Duration::from_secs(60);

struct PendingEntry {
    uid: u32,
    waiters: Vec<Sender<bool>>,
}

struct PendingState {
    by_reqid: HashMap<u64, PendingEntry>,
    by_uid: HashMap<u32, u64>,
}

type Pending = Arc<Mutex<PendingState>>;

struct SudaemonLockGuard {
    _lock_file: File,
}

impl SudaemonLockGuard {
    fn acquire() -> Result<Option<Self>> {
        utils::ensure_dir_exists(defs::WORKING_DIR)?;
        let file = OpenOptions::new()
            .read(true)
            .write(true)
            .create(true)
            .truncate(false)
            .mode(0o600)
            .open(defs::SUDAEMON_LOCK_PATH)
            .with_context(|| format!("failed to open {}", defs::SUDAEMON_LOCK_PATH))?;

        if try_lock_file(&file)? {
            return Ok(Some(Self { _lock_file: file }));
        }
        Ok(None)
    }
}

fn try_lock_file(file: &File) -> io::Result<bool> {
    let ret = unsafe { libc::flock(file.as_raw_fd(), libc::LOCK_EX | libc::LOCK_NB) };
    if ret == 0 {
        return Ok(true);
    }

    let err = io::Error::last_os_error();
    if let Some(code) = err.raw_os_error()
        && (code == libc::EWOULDBLOCK || code == libc::EAGAIN)
    {
        return Ok(false);
    }
    if err.kind() == ErrorKind::WouldBlock {
        return Ok(false);
    }
    Err(err)
}

fn next_reqid() -> u64 {
    static COUNTER: AtomicU64 = AtomicU64::new(1);
    COUNTER.fetch_add(1, Ordering::Relaxed)
}

fn manager_package() -> &'static str {
    static PKG: OnceLock<String> = OnceLock::new();
    PKG.get_or_init(|| defs::DEFAULT_PACKAGE_NAME.to_string())
}

/// Check if `uid` belongs to the KernelSU Manager app itself by reading
/// `/data/system/packages.list`. Prompting the manager for its own `su` call
/// would deadlock its splash/startup screen if its signing key didn't match
/// the currently loaded `kernelsu.ko`.
fn is_manager_uid(uid: u32) -> bool {
    let app_id = uid % 100_000;
    let Ok(content) = std::fs::read_to_string("/data/system/packages.list") else {
        return false;
    };
    let pkg = manager_package();
    content.lines().any(|line| {
        let mut parts = line.split_whitespace();
        parts.next() == Some(pkg)
            && parts
                .next()
                .and_then(|s| s.parse::<u32>().ok())
                .is_some_and(|id| id == app_id)
    })
}

/// Close all inherited file descriptors above stderr so a newly spawned
/// daemon never holds a caller's stdout/stderr/control pipes open.
fn close_extra_fds() {
    let max_fd = unsafe { libc::sysconf(libc::_SC_OPEN_MAX) };
    let limit = if max_fd > 3 {
        i32::try_from(max_fd.min(4096)).unwrap_or(1024)
    } else {
        1024
    };
    for fd in 3..limit {
        unsafe {
            libc::close(fd);
        }
    }
}

// ---------------------------------------------------------------------------
// Daemon
// ---------------------------------------------------------------------------

/// Spawn `ksud sudaemon` detached, if it is not already running.
pub fn spawn_sudaemon() -> Result<()> {
    if utils::create_daemon(true)? {
        close_extra_fds();
        let exe = if Path::new(defs::DAEMON_PATH).exists() {
            defs::DAEMON_PATH
        } else {
            "/proc/self/exe"
        };
        let mut command = Command::new(exe);
        command
            .arg("sudaemon")
            .env("PATH", ANDROID_ENV_PATH)
            .env("ANDROID_ROOT", "/system")
            .env("ANDROID_DATA", "/data")
            .stdin(Stdio::null())
            .stdout(Stdio::null())
            .stderr(Stdio::null())
            .current_dir("/");
        let err = command.exec();
        error!("failed to exec sudaemon ({exe}): {err:#}");
        unsafe {
            libc::_exit(1);
        }
    }
    Ok(())
}

pub fn ensure_sudaemon_running() -> Result<()> {
    if UnixStream::connect(socket_path()).is_ok() {
        return Ok(());
    }
    spawn_sudaemon()
}

pub fn run_sudaemon() -> Result<()> {
    let Some(_lock_guard) = SudaemonLockGuard::acquire()? else {
        info!("sudaemon lock is held, skipping start");
        return Ok(());
    };

    let path = socket_path();
    // A stale socket file from a previous boot would make bind() fail with
    // EADDRINUSE even though nobody is listening.
    let _ = std::fs::remove_file(&path);

    let listener =
        UnixListener::bind(&path).with_context(|| format!("bind su daemon socket at {path}"))?;
    // Root-only; the clients and the manager's reply command all run as root.
    let _ = std::fs::set_permissions(&path, std::fs::Permissions::from_mode(0o600));

    info!("sudaemon listening on {path}");

    let pending: Pending = Arc::new(Mutex::new(PendingState {
        by_reqid: HashMap::new(),
        by_uid: HashMap::new(),
    }));

    for stream in listener.incoming() {
        match stream {
            Ok(stream) => {
                let pending = Arc::clone(&pending);
                std::thread::spawn(move || {
                    if let Err(e) = handle_conn(stream, &pending) {
                        warn!("sudaemon connection error: {e:#}");
                    }
                });
            }
            Err(e) => {
                warn!("sudaemon accept failed: {e:#}");
            }
        }
    }

    Ok(())
}

fn handle_conn(stream: UnixStream, pending: &Pending) -> Result<()> {
    let mut reader = BufReader::new(stream.try_clone().context("clone su daemon stream")?);
    let mut line = String::new();
    reader.read_line(&mut line).context("read request line")?;
    let line = line.trim_end();
    let fields: Vec<&str> = line.split('\t').collect();

    match fields.first().copied() {
        Some("REQ") => handle_request(stream, pending, &fields),
        Some("REPLY") => handle_reply(pending, &fields),
        other => bail!("unknown su daemon command: {other:?}"),
    }
}

fn resolve_pending(pending: &Pending, reqid: u64, allow: bool) -> bool {
    let entry = {
        let mut guard = pending.lock().unwrap();
        let entry = guard.by_reqid.remove(&reqid);
        if let Some(ref e) = entry
            && guard.by_uid.get(&e.uid).copied() == Some(reqid)
        {
            guard.by_uid.remove(&e.uid);
        }
        entry
    };

    let Some(entry) = entry else {
        return false;
    };
    for tx in entry.waiters {
        let _ = tx.send(allow);
    }
    true
}

/// `REQ\t<uid>\t<pid>` — a request client is blocking for a decision.
fn handle_request(mut stream: UnixStream, pending: &Pending, fields: &[&str]) -> Result<()> {
    let uid: u32 = fields
        .get(1)
        .and_then(|s| s.parse().ok())
        .context("missing/invalid uid in REQ")?;
    let pid: i32 = fields.get(2).and_then(|s| s.parse().ok()).unwrap_or(-1);

    if is_manager_uid(uid) {
        warn!("ignoring self su request from manager uid={uid} pid={pid}");
        stream.write_all(b"deny\n").context("write deny")?;
        return Ok(());
    }

    let (tx, rx) = channel::<bool>();

    // Deduplicate concurrent requests for the same UID so multi-call root
    // libraries (e.g. libsu) share one popup instead of stacking prompts.
    let (reqid, is_leader) = {
        let mut guard = pending.lock().unwrap();
        let existing = guard.by_uid.get(&uid).copied();
        let res = if let Some(active_id) = existing
            && let Some(entry) = guard.by_reqid.get_mut(&active_id)
        {
            entry.waiters.push(tx);
            (active_id, false)
        } else {
            let id = next_reqid();
            guard.by_reqid.insert(
                id,
                PendingEntry {
                    uid,
                    waiters: vec![tx],
                },
            );
            guard.by_uid.insert(uid, id);
            (id, true)
        };
        drop(guard);
        res
    };

    if is_leader {
        info!("su request #{reqid}: uid={uid} pid={pid}");
        if let Err(e) = launch_prompt(reqid, uid, pid) {
            // Could not show UI -> fail closed (deny) rather than hang callers.
            error!("failed to launch su prompt for #{reqid}: {e:#}");
            resolve_pending(pending, reqid, false);
        }
    } else {
        info!("su request for uid={uid} pid={pid} joined active #{reqid}");
    }

    let allow = rx.recv_timeout(DECISION_TIMEOUT).unwrap_or_else(|_| {
        info!("su request #{reqid} timed out, denying");
        if is_leader {
            resolve_pending(pending, reqid, false);
        }
        false
    });

    let reply = if allow { "allow\n" } else { "deny\n" };
    stream
        .write_all(reply.as_bytes())
        .context("write decision")?;
    info!("su request #{reqid}: {}", reply.trim_end());
    Ok(())
}

/// `REPLY\t<reqid>\t<allow|deny>` — the manager delivered a decision.
fn handle_reply(pending: &Pending, fields: &[&str]) -> Result<()> {
    let reqid: u64 = fields
        .get(1)
        .and_then(|s| s.parse().ok())
        .context("missing/invalid reqid in REPLY")?;
    let allow = matches!(fields.get(2).copied(), Some("allow"));

    if !resolve_pending(pending, reqid, allow) {
        warn!("su reply for unknown/expired request #{reqid}");
    }
    Ok(())
}

fn try_launch_cmd(program: &str, args: &[&str]) -> Result<()> {
    let output = Command::new(program)
        .args(args)
        .env("PATH", ANDROID_ENV_PATH)
        .env("ANDROID_ROOT", "/system")
        .env("ANDROID_DATA", "/data")
        .stdin(Stdio::null())
        .output()
        .with_context(|| format!("spawn {program}"))?;

    let stdout = String::from_utf8_lossy(&output.stdout);
    let stderr = String::from_utf8_lossy(&output.stderr);
    let has_error = !output.status.success()
        || stdout.contains("Error:")
        || stderr.contains("Error:")
        || stderr.contains("Exception");

    if has_error {
        bail!(
            "{program} exited with {}: stdout={} stderr={}",
            output.status,
            stdout.trim(),
            stderr.trim()
        );
    }
    Ok(())
}

/// Launch the manager's popup activity for this request.
fn launch_prompt(reqid: u64, uid: u32, pid: i32) -> Result<()> {
    let component = format!(
        "{}/me.weishu.kernelsu.ui.SuRequestActivity",
        manager_package()
    );
    let reqid_s = reqid.to_string();
    let uid_s = uid.to_string();
    let pid_s = pid.to_string();

    let attempts: [(&str, &[&str]); 3] = [
        (
            "/system/bin/cmd",
            &[
                "activity",
                "start",
                "--user",
                "current",
                "-n",
                &component,
                "-a",
                "android.intent.action.MAIN",
                "-f",
                "0x10800000",
                "--el",
                "ksu_reqid",
                &reqid_s,
                "--ei",
                "ksu_uid",
                &uid_s,
                "--ei",
                "ksu_pid",
                &pid_s,
            ],
        ),
        (
            "/system/bin/cmd",
            &[
                "activity",
                "start",
                "--user",
                "0",
                "-n",
                &component,
                "-a",
                "android.intent.action.MAIN",
                "-f",
                "0x10800000",
                "--el",
                "ksu_reqid",
                &reqid_s,
                "--ei",
                "ksu_uid",
                &uid_s,
                "--ei",
                "ksu_pid",
                &pid_s,
            ],
        ),
        (
            "/system/bin/am",
            &[
                "start",
                "--user",
                "0",
                "-n",
                &component,
                "-a",
                "android.intent.action.MAIN",
                "-f",
                "0x10800000",
                "--el",
                "ksu_reqid",
                &reqid_s,
                "--ei",
                "ksu_uid",
                &uid_s,
                "--ei",
                "ksu_pid",
                &pid_s,
            ],
        ),
    ];

    let mut last_err = None;
    for (program, args) in attempts {
        let Err(e) = try_launch_cmd(program, args) else {
            return Ok(());
        };
        warn!("launch_prompt attempt failed ({program}): {e:#}");
        last_err = Some(e);
    }

    Err(last_err.unwrap_or_else(|| anyhow::anyhow!("all launch_prompt attempts failed")))
}

// ---------------------------------------------------------------------------
// Request client (called from su::root_shell when KSU_SU_REQUEST is set)
// ---------------------------------------------------------------------------

fn connect_to_daemon() -> Result<UnixStream> {
    let path = socket_path();
    // Fast path: daemon already running.
    if let Ok(s) = UnixStream::connect(&path) {
        return Ok(s);
    }
    // Daemon not yet running; start it and wait up to 2 s.
    spawn_sudaemon()?;
    for _ in 0..20 {
        std::thread::sleep(Duration::from_millis(100));
        if let Ok(s) = UnixStream::connect(&path) {
            return Ok(s);
        }
    }
    UnixStream::connect(&path).context("connect to sudaemon after spawn")
}

/// Ask the daemon for a decision. Returns true if the user allowed root.
pub fn request_decision(uid: u32) -> Result<bool> {
    let pid = std::process::id();
    let mut stream = connect_to_daemon().context("connect to sudaemon")?;
    stream
        .set_read_timeout(Some(DECISION_TIMEOUT + Duration::from_secs(5)))
        .ok();
    writeln!(stream, "REQ\t{uid}\t{pid}").context("send su request")?;
    stream.flush().ok();

    let mut reader = BufReader::new(stream);
    let mut line = String::new();
    reader.read_line(&mut line).context("read su decision")?;
    Ok(line.trim_end() == "allow")
}

// ---------------------------------------------------------------------------
// Reply command (run by the manager as root)
// ---------------------------------------------------------------------------

pub fn send_reply(reqid: u64, allow: bool) -> Result<()> {
    let mut stream = UnixStream::connect(socket_path()).context("connect to sudaemon")?;
    let decision = if allow { "allow" } else { "deny" };
    writeln!(stream, "REPLY\t{reqid}\t{decision}").context("send su reply")?;
    stream.flush().ok();
    Ok(())
}
