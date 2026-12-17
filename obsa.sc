// Aeterna Freax Enterprise - observatory diagnostics (mock)
// Requires: Carpet + CompSystem 2.2.0
// Load:    /script load aeterna_freax_mock_servers global
// Install: /aeterna_freax_mock_servers install <monitor_pos>
// Remove:  /aeterna_freax_mock_servers remove <monitor_pos>
//
// Commands (see "help"): sd.check, status, copy coords, sysinfo, ping X,
//                        log, uptime, whoami
// Hidden:  ops.service <A-F> <on|off>, clear, matrix
//
// Calibration ("copy coords"), 3 stages:
//   1 SYNC       reboot DOWN nodes, skip UP ones (reboot disturbs a neighbour later)
//   2 FREQ       find the hidden carrier frequency with "scan <MHz>" (signal meter)
//   3 PHASE LOCK align the received signal with "phase left/right"
//
// Calibration holds while all 6 nodes stay UP. If a node drops, it drifts.
//
// Demo only: satellite states are simulated in this script.
// The real CompSystem server devices are not created or controlled here.
//
// Layout: scale 1 = 12 rows, about 20 characters per line.

__config() -> {
    'scope' -> 'global',
    'commands' -> {
        'install <pos>' -> _(pos) -> set_os(pos, global_os),
        'remove <pos>'  -> _(pos) -> set_os(pos, null)
    }
};

// ---------- constants ----------
global_os          = 'aeterna_freax';
global_boot_label  = 'Verifying nodes...';
global_check_label = 'Checking nodes...';
global_rule        = '&8--------------------';
global_nodes       = ['A', 'B', 'C', 'D', 'E', 'F'];
global_next        = {'A' -> 'B', 'B' -> 'C', 'C' -> 'D', 'D' -> 'E', 'E' -> 'F', 'F' -> 'A'};
global_start_tick  = tick_time();

// Island position copied by "copy coords" (X, Y, Z).
global_island = [-4395.23, 216.13, 653.54];
// Extra values from the spec, not used yet: 689.25, 46.24

// Mock satellite availability. D starts offline for testing.
global_satellite = {
    'A' -> true, 'B' -> true, 'C' -> true,
    'D' -> false, 'E' -> true, 'F' -> true
};

// ---------- calibration state ----------
global_cal = {
    'active' -> false, 'stage' -> 1,
    'round' -> 1, 'rounds' -> 4, 'node' -> 'A',
    'target' -> 500, 'left' -> 9, 'last' -> 0, 'sig' -> 0
};
global_cal_pc   = '';
global_cal_done = false;

// PHASE LOCK: the received signal is the reference shifted by an offset.
global_phase_wave   = '/---_---/---';
global_phase_chars  = split('', global_phase_wave);
global_phase_offset = 0;

// Event log shown by the "log" command (last 20 entries kept).
global_log = [];

// ---------- state helpers ----------
set_os(pos, os) -> (
    if(pc_set_os(pos, os),
        'Aeterna Freax ' + if(os, 'installed', 'removed'),
        'No monitor found at ' + pos
    )
);

is_aeterna(pc) -> (
    info = pc_info(pc);
    info != null && info:'os' == global_os
);

sat_total() -> length(global_nodes);

sat_count() -> (
    n = 0;
    for(global_nodes, if(global_satellite:_, n += 1));
    n
);

all_up() -> sat_count() == sat_total();

// Seconds since the script was loaded.
secs() -> floor((tick_time() - global_start_tick) / 20);

pick_node() -> global_nodes:floor(rand(length(global_nodes)));

reboot_node(n) -> global_satellite:n = true;

drop_neighbor(n) -> global_satellite:(global_next:n) = false;

log_add(msg) -> (
    put(global_log, null, '&8+' + secs() + 's &7' + msg);
    if(length(global_log) > 20, delete(global_log:0))
);

state_word(up) -> if(up, '&aUP', '&cDOWN');

// ---------- drawing helpers ----------
// One node cell; the state is padded to 5 characters so columns line up.
sat_cell(n) -> '&f' + n + ' ' + if(global_satellite:n, '&aUP   ', '&cDOWN ');

sat_pair(a, b) -> ' ' + sat_cell(a) + '  ' + sat_cell(b);

screen_head(sub) -> ['&b&lAETERNA FREAX', '&7' + sub];

// Draw a full screen: header, rule, then body (a list of lines).
draw(pc, sub, body) -> (
    pc_scale(pc, 1);
    pc_screen(pc, screen_head(sub), global_rule, body)
);

// ---------- screens ----------
show_boot(pc) -> (
    draw(pc, 'BOOT', [
        '&7[ OK ] kernel',
        '&7[ OK ] radio.core',
        '&7[ OK ] sat.link',
        '&7[ ..] node scan'
    ]);
    pc_progress(pc, 60, global_boot_label)
);

show_desktop(pc, note) -> draw(pc, 'READY', [
    '&aSYSTEM     ONLINE',
    '&aSAT LINK   READY',
    '&aNODES      ' + sat_count() + '/' + sat_total(),
    '&aCALIB      ' + if(global_cal_done, 'HOLD', 'NONE'),
    '',
    '&7Type &fhelp &7for list',
    note,
    '&7> _'
]);

show_locked(pc, note) -> draw(pc, 'LOCKED', [
    sat_pair('A', 'B'),
    sat_pair('C', 'D'),
    sat_pair('E', 'F'),
    global_rule,
    '&eNODES ONLINE ' + sat_count() + '/' + sat_total(),
    '&c&lSYSTEM LOCKED',
    note,
    '&eRun sd.check'
]);

show_status(pc, note) -> (
    if(all_up(), show_desktop(pc, note), show_locked(pc, note))
);

show_help(pc) -> draw(pc, 'COMMANDS', [
    '&fsd.check    &7scan',
    '&fstatus      &7show',
    '&fcopy coords &7calib',
    '&fsysinfo     &7system',
    '&fping X      &7node',
    '&flog         &7events',
    '&fuptime      &7time',
    '&fwhoami      &7user',
    '&fhelp        &7list'
]);

show_sysinfo(pc) -> (
    cal = if(!global_cal_done, 'NONE', if(all_up(), 'LOCKED IN', 'DRIFTING'));
    draw(pc, 'SYSINFO', [
        '&fOS   &7Aeterna Freax',
        '&fKRN  &7aet-6.9-ent',
        '&fUP   &7' + secs() + 's',
        '&fNODE &7' + sat_count() + '/' + sat_total() + ' online',
        '&fCAL  &7' + cal,
        '&fHOST &7obs-01',
        global_rule,
        '&7Type &fstatus &7to exit'
    ])
);

show_log(pc) -> (
    n = length(global_log);
    body = if(n == 0, ['&7(empty)'], slice(global_log, max(0, n - 8), n));
    draw(pc, 'EVENT LOG', body)
);

show_check(pc) -> draw(pc, 'SAT CHECK', [
    '&7aet.obs.systems.',
    '&7  satellite.service',
    '&fNodes required: ' + sat_total(),
    ''
]);

show_report(pc) -> (
    n = sat_count();
    ok = n == sat_total();
    draw(pc, 'SAT REPORT', [
        '&7aet.obs.systems.',
        '&7  satellite.service',
        sat_pair('A', 'B'),
        sat_pair('C', 'D'),
        sat_pair('E', 'F'),
        global_rule,
        '&eNODES ONLINE ' + n + '/' + sat_total(),
        if(ok, '&a&lPASS  ALL NODES UP', '&c&lFAIL  ' + (sat_total() - n) + ' DOWN'),
        if(ok, '&aAccess granted', '&eRestore all nodes')
    ])
);

show_coords(pc) -> draw(pc, 'COORDS', [
    '&a&lSATELLITE ALIGNED',
    '&a&lCOORDS COPIED',
    '',
    '&fX  &e' + global_island:0,
    '&fY  &e' + global_island:1,
    '&fZ  &e' + global_island:2,
    global_rule,
    '&7Type &fstatus &7to exit'
]);

// ---------- calibration screens ----------
show_cal_sync(pc, note) -> (
    n = global_cal:'node';
    draw(pc, 'CALIBRATION', [
        '&fStg 1/3 SYNC r' + global_cal:'round' + '/' + global_cal:'rounds',
        '&eNode ' + n + ': ' + state_word(global_satellite:n),
        '&7DOWN=reboot UP=skip',
        sat_pair('A', 'B'),
        sat_pair('C', 'D'),
        sat_pair('E', 'F'),
        global_rule,
        note,
        '&7cancel to quit'
    ])
);

show_cal_freq(pc, note) -> (
    sig = global_cal:'sig';
    last = global_cal:'last';
    draw(pc, 'CALIBRATION', [
        '&fStg 2/3 FREQ',
        '&7Band 100-999 MHz',
        '&eScans left: ' + global_cal:'left',
        if(last == 0, '&7No scan yet', '&fLast ' + last + ' MHz'),
        '&bSIG ' + pc_bar(sig, 10) + ' ' + sig + '%',
        note,
        '&7scan N    cancel'
    ])
);

show_cal_phase(pc, note) -> draw(pc, 'CALIBRATION', [
    '&fStg 3/3 PHASE',
    '&bREF ' + global_phase_wave,
    '&eRX  ' + phase_wave(global_phase_offset),
    '&7Align signals',
    note,
    '&7phase left/right',
    '&7cancel to quit'
]);

show_cal(pc, note) -> (
    stage = global_cal:'stage';
    if(
        stage == 1, show_cal_sync(pc, note),
        stage == 2, show_cal_freq(pc, note),
        show_cal_phase(pc, note)
    )
);

// ---------- calibration logic ----------
// Stage 1: a random node. Often forced DOWN so there is something to fix.
new_sync_round() -> (
    n = pick_node();
    if(rand(1) < 0.6, global_satellite:n = false);
    global_cal:'node' = n
);

// Stage 2: new hidden frequency.
new_target() -> (
    global_cal:'target' = 100 + floor(rand(900));
    global_cal:'left' = 9;
    global_cal:'last' = 0;
    global_cal:'sig' = 0
);

// Stage 3: random non-zero phase offset (1..5).
new_phase() -> global_phase_offset = 1 + floor(rand(5));

// The reference signal rotated right by `offset` characters.
phase_wave(offset) -> (
    size = length(global_phase_chars);
    out = '';
    for(range(size), out += global_phase_chars:((_ - offset + size) % size));
    out
);

start_cal(pc) -> (
    global_cal_pc = pc;
    global_cal:'active' = true;
    global_cal:'stage' = 1;
    global_cal:'round' = 1;
    new_sync_round();
    log_add('cal start');
    show_cal(pc, '&7Calibration started')
);

sync_fail(pc) -> (
    global_cal:'round' = 1;
    new_sync_round();
    log_add('sync fail');
    show_cal(pc, '&cWrong. Restart')
);

sync_advance(pc) -> (
    n = global_cal:'node';
    r = global_cal:'round';
    done = if(global_satellite:n, 'skip ' + n, 'reboot ' + n);

    if(!global_satellite:n, (
        reboot_node(n);
        // From round 3 on, rebooting a node knocks out its neighbour.
        if(r >= 3, drop_neighbor(n))
    ));

    global_cal:'round' = r + 1;

    if(
        r + 1 > global_cal:'rounds',
        (
            for(global_nodes, global_satellite:_ = true);
            global_cal:'stage' = 2;
            new_target();
            log_add('sync ok');
            show_cal(pc, '&aSync complete')
        ),
        (
            new_sync_round();
            show_cal(pc, '&aOK: ' + done)
        )
    )
);

// SYNC accepts "reboot" or "reboot <node>" for DOWN nodes; UP nodes are skipped.
cal_sync(pc, cmd, arg, extra) -> (
    n = global_cal:'node';
    correct = if(
        global_satellite:n,
        cmd == 'skip' && arg == '' && extra == '',
        cmd == 'reboot' && (arg == '' || arg == lower(n)) && extra == ''
    );
    if(correct, sync_advance(pc), sync_fail(pc))
);

cal_freq(pc, cmd, arg) -> (
    n = number(arg);
    if(
        cmd != 'scan', show_cal(pc, '&cUse: scan <MHz>'),
        n == null || n < 100 || n > 999, show_cal(pc, '&cRange 100-999'),
        (
            diff = abs(n - global_cal:'target');
            sig = max(0, 100 - round(diff * 100 / 300));
            global_cal:'last' = n;
            global_cal:'sig' = sig;
            global_cal:'left' = global_cal:'left' - 1;

            if(
                diff <= 3,
                (
                    global_cal:'stage' = 3;
                    new_phase();
                    log_add('freq lock');
                    show_cal(pc, '&aCarrier locked')
                ),
                global_cal:'left' <= 0,
                (
                    new_target();
                    log_add('freq lost');
                    show_cal(pc, '&cSignal lost. Retry')
                ),
                show_cal(pc, if(sig > 80, '&aHOT', sig > 50, '&eWARM', '&9COLD'))
            )
        )
    )
);

// PHASE LOCK: rotate the received signal until it matches REF.
phase_cal(pc, cmd, arg) -> (
    if(
        cmd != 'phase' || (arg != 'left' && arg != 'right'),
        show_cal(pc, '&cUse phase left/right'),
        (
            size = length(global_phase_chars);
            shift = if(arg == 'left', -1, 1);
            global_phase_offset = (global_phase_offset + shift + size) % size;

            if(
                global_phase_offset == 0,
                (
                    global_cal:'active' = false;
                    global_cal_done = true;
                    log_add('phase locked');
                    show_coords(pc)
                ),
                show_cal(pc, '&ePhase mismatch')
            )
        )
    )
);

answer_cal(pc, cmd, arg, extra) -> (
    stage = global_cal:'stage';
    if(
        stage == 1, cal_sync(pc, cmd, arg, extra),
        stage == 2, cal_freq(pc, cmd, arg),
        phase_cal(pc, cmd, arg)
    )
);

cancel_cal(pc) -> (
    global_cal:'active' = false;
    log_add('cal abort');
    show_status(pc, '&7Calib cancelled')
);

// ---------- commands ----------
start_check(pc) -> (
    show_check(pc);
    pc_progress(pc, 80, global_check_label)
);

set_node(pc, node, state) -> (
    n = upper(node);
    if(
        !has(global_satellite, n), show_status(pc, '&cNode must be A-F'),
        state != 'on' && state != 'off', show_status(pc, '&cState: on or off'),
        (
            up = state == 'on';
            global_satellite:n = up;
            log_add('node ' + n + if(up, ' up', ' down'));
            show_status(pc, '&7' + n + ' set ' + state_word(up))
        )
    )
);

ping_node(pc, node) -> (
    n = upper(node);
    if(
        !has(global_satellite, n), show_status(pc, '&cUsage: ping A-F'),
        global_satellite:n, show_status(pc, '&a' + n + ': ' + (8 + floor(rand(30))) + ' ms'),
        show_status(pc, '&c' + n + ': timeout')
    )
);

copy_coords(pc) -> (
    if(
        global_cal_done && all_up(), show_coords(pc),
        global_cal_done, (
            // A node dropped after lock: calibration drifted, redo it.
            global_cal_done = false;
            log_add('calib drift');
            start_cal(pc)
        ),
        start_cal(pc)
    )
);

matrix_off(pc) -> pc_color(pc, '#55FF55');

run_command(pc, cmd, arg1, arg2, who) -> (
    if(
        cmd == '',            show_status(pc, ''),
        cmd == 'help',        show_help(pc),
        cmd == 'status',      show_status(pc, ''),
        cmd == 'clear',       show_status(pc, ''),
        cmd == 'sd.check',    start_check(pc),
        cmd == 'sysinfo',     show_sysinfo(pc),
        cmd == 'log',         show_log(pc),
        cmd == 'ping',        ping_node(pc, arg1),
        cmd == 'uptime',      show_status(pc, '&7up ' + secs() + 's'),
        cmd == 'whoami',      show_status(pc, '&f@' + who),
        cmd == 'matrix',      (pc_rainbow(pc, 40); schedule(100, 'matrix_off', pc)),
        cmd == 'copy',        if(arg1 == 'coords', copy_coords(pc), show_status(pc, '&cUsage: copy coords')),
        cmd == 'ops.service', set_node(pc, arg1, arg2),
        show_status(pc, '&cUnknown: ' + cmd)
    )
);

// ---------- events ----------
on_boot(args) -> (
    pc = args:0;
    if(is_aeterna(pc), (
        log_add('boot');
        show_boot(pc)
    ))
);

on_progress_done(args) -> (
    [pc, label] = args;
    if(is_aeterna(pc),
        if(
            label == global_boot_label, show_status(pc, ''),
            label == global_check_label, (
                log_add('sat check');
                show_report(pc)
            )
        )
    )
);

on_input(args) -> (
    [pc, input, who] = args;
    if(is_aeterna(pc), (
        words = split(' +', input);
        if(length(words) > 0 && words:0 == '', delete(words:0));
        cmd  = if(length(words) > 0, lower(words:0), '');
        arg1 = if(length(words) > 1, lower(words:1), '');
        arg2 = if(length(words) > 2, lower(words:2), '');
        arg3 = if(length(words) > 3, lower(words:3), '');

        // While calibrating, input goes to the game only.
        if(
            global_cal:'active' && global_cal_pc == pc,
            if(cmd == 'cancel', cancel_cal(pc), answer_cal(pc, cmd, arg1, arg2 + if(arg3 == '', '', ' ' + arg3))),
            run_command(pc, cmd, arg1, arg2, who)
        )
    ))
);

handle_event('pc_boot', 'on_boot');
handle_event('pc_progress_done', 'on_progress_done');
handle_event('pc_input', 'on_input');
