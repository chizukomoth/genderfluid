// Aeterna Freax Enterprise — observatory diagnostics (mock)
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
//   1 SYNC     reboot DOWN nodes, skip UP ones (reboot disturbs a neighbour later)
//   2 FREQ     find the hidden carrier frequency with "scan <MHz>" (signal meter)
//   3 DECRYPT  crack a 4-char hex key, Mastermind style: "key XXXX"
// Calibration holds while all 6 nodes stay UP. If a node drops, it drifts.
//
// Demo only: satellite states are simulated in this script.
// The real CompSystem server devices are not created or controlled here.
//
// Layout: native scale 1 = 12 rows, about 20 characters per line.

__config() -> {
    'scope' -> 'global',
    'commands' -> {
        'install <pos>' -> _(pos) -> pc_set_os(pos, 'aeterna_freax'),
        'remove <pos>' -> _(pos) -> pc_set_os(pos, null)
    }
};

// ---------- constants ----------
global_os = 'aeterna_freax';
global_boot_label = 'Verifying nodes...';
global_check_label = 'Checking nodes...';
global_rule = '&8--------------------';
global_nodes = ['A', 'B', 'C', 'D', 'E', 'F'];
global_next = {'A' -> 'B', 'B' -> 'C', 'C' -> 'D', 'D' -> 'E', 'E' -> 'F', 'F' -> 'A'};
global_lock_chars = 'ABCDEF0123456789';

// Island position copied by "copy coords" (X, Y, Z).
global_island = [-4395.23, 216.13, 653.54];
// Extra values from the spec, not used yet: 689.25, 46.24

// Mock satellite availability. D starts offline for testing.
global_satellite = {
    'A' -> true,
    'B' -> true,
    'C' -> true,
    'D' -> false,
    'E' -> true,
    'F' -> true
};

// ---------- calibration state ----------
global_cal = {
    'active' -> false, 'stage' -> 1,
    'round' -> 1, 'rounds' -> 4, 'node' -> 'A',
    'target' -> 500, 'left' -> 9, 'last' -> 0, 'sig' -> 0,
    'code' -> '', 'tries' -> 7, 'hist' -> []
};
global_cal_pc = '';
global_cal_done = false;

// Event log shown by the "log" command.
global_log = [];

// ---------- state helpers ----------
is_aeterna(pc) -> pc_info(pc):'os' == global_os;

sat_total() -> length(global_nodes);

sat_count() -> (
    n = 0;
    for(global_nodes, if(global_satellite:_, n += 1));
    n
);

all_up() -> sat_count() == sat_total();

secs() -> floor(tick_time() / 20);

pick_node() -> global_nodes:floor(rand(length(global_nodes)));

reboot_node(n) -> global_satellite:n = true;

drop_neighbor(n) -> (
    m = global_next:n;
    global_satellite:m = false
);

log_add(msg) -> (
    put(global_log, null, '&8+' + secs() + 's &7' + msg);
    if(length(global_log) > 20, delete(global_log:0))
);

// ---------- drawing helpers ----------
// One node, always four characters for the state so columns line up.
sat_cell(n) -> '&f' + n + ' ' + if(global_satellite:n, '&aUP  ', '&cDOWN');

sat_pair(a, b) -> ' ' + sat_cell(a) + '   ' + sat_cell(b);

screen_head(sub) -> ['&b&lAETERNA FREAX', '&7' + sub];

// ---------- screens ----------
show_boot(pc) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('BOOT'),
        global_rule,
        '&7[ OK ] kernel',
        '&7[ OK ] radio.core',
        '&7[ OK ] sat.link',
        '&7[ ..] node scan'
    );
    pc_progress(pc, 60, global_boot_label)
);

show_desktop(pc, note) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('READY'),
        global_rule,
        '&aSYSTEM     ONLINE',
        '&aSAT LINK   READY',
        '&aNODES      ' + sat_count() + '/' + sat_total(),
        '&aCALIB      ' + if(global_cal_done, 'HOLD', 'NONE'),
        '',
        '&7Type &fhelp &7for list',
        note,
        '&7> _'
    )
);

show_locked(pc, note) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('LOCKED'),
        global_rule,
        sat_pair('A', 'B'),
        sat_pair('C', 'D'),
        sat_pair('E', 'F'),
        global_rule,
        '&eNODES ONLINE ' + sat_count() + '/' + sat_total(),
        '&c&lSYSTEM LOCKED',
        note,
        '&eRun sd.check'
    )
);

show_status(pc, note) -> (
    if(all_up(), show_desktop(pc, note), show_locked(pc, note))
);

show_help(pc) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('COMMANDS'),
        global_rule,
        '&fsd.check    &7scan',
        '&fstatus      &7show',
        '&fcopy coords &7calib',
        '&fsysinfo     &7system',
        '&fping X      &7node',
        '&flog         &7events',
        '&fuptime      &7time',
        '&fwhoami      &7user',
        '&fhelp        &7list'
    )
);

show_sysinfo(pc) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('SYSINFO'),
        global_rule,
        '&fOS   &7Aeterna Freax',
        '&fKRN  &7aet-6.9-ent',
        '&fUP   &7' + secs() + 's',
        '&fNODE &7' + sat_count() + '/' + sat_total() + ' online',
        '&fCAL  &7' + if(global_cal_done && all_up(), 'LOCKED IN',
                         if(global_cal_done, 'DRIFTING', 'NONE')),
        '&fHOST &7obs-01',
        global_rule,
        '&7Type &fstatus &7to exit'
    )
);

show_log(pc) -> (
    pc_scale(pc, 1);
    n = length(global_log);
    start = max(0, n - 8);
    pc_screen(pc,
        screen_head('EVENT LOG'),
        global_rule,
        if(n == 0, '&7(empty)', slice(global_log, start, n))
    )
);

start_check(pc) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('SAT CHECK'),
        global_rule,
        '&7aet.obs.systems.',
        '&7  satellite.service',
        '&fNodes required: 6',
        ''
    );
    pc_progress(pc, 80, global_check_label)
);

show_report(pc) -> (
    pc_scale(pc, 1);
    n = sat_count();
    pc_screen(pc,
        screen_head('SAT REPORT'),
        global_rule,
        '&7aet.obs.systems.',
        '&7  satellite.service',
        sat_pair('A', 'B'),
        sat_pair('C', 'D'),
        sat_pair('E', 'F'),
        global_rule,
        '&eNODES ONLINE ' + n + '/' + sat_total(),
        if(n == sat_total(),
            '&a&lPASS  ALL NODES UP',
            '&c&lFAIL  ' + (sat_total() - n) + ' DOWN'),
        if(n == sat_total(), '&aAccess granted', '&eRestore all nodes')
    )
);

show_coords(pc) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('COORDS'),
        global_rule,
        '&a&lLASER ALIGNED',
        '&a&lCOORDS COPIED',
        '',
        '&fX  &e' + global_island:0,
        '&fY  &e' + global_island:1,
        '&fZ  &e' + global_island:2,
        global_rule,
        '&7Type &fstatus &7to exit'
    )
);

// ---------- calibration screens ----------
show_cal_sync(pc, note) -> (
    n = global_cal:'node';
    pc_screen(pc,
        screen_head('CALIBRATION'),
        global_rule,
        '&fStg 1/3 SYNC r' + global_cal:'round' + '/' + global_cal:'rounds',
        '&eNode ' + n + ': ' + if(global_satellite:n, '&aUP', '&cDOWN'),
        '&7DOWN=reboot UP=skip',
        sat_pair('A', 'B'),
        sat_pair('C', 'D'),
        sat_pair('E', 'F'),
        global_rule,
        note,
        '&7cancel to quit'
    )
);

show_cal_freq(pc, note) -> (
    sig = global_cal:'sig';
    pc_screen(pc,
        screen_head('CALIBRATION'),
        global_rule,
        '&fStg 2/3 FREQ',
        '&7Band 100-999 MHz',
        '&eScans left: ' + global_cal:'left',
        if(global_cal:'last' == 0, '&7No scan yet', '&fLast ' + global_cal:'last' + ' MHz'),
        '&bSIG ' + pc_bar(sig, 10) + ' ' + sig + '%',
        note,
        '&7scan N    cancel'
    )
);

hist_line(i) -> (
    h = global_cal:'hist';
    k = max(0, length(h) - 3) + i;
    if(k < length(h), h:k, '')
);

show_cal_key(pc, note) -> (
    pc_screen(pc,
        screen_head('CALIBRATION'),
        global_rule,
        '&fStg 3/3 DECRYPT',
        '&eTries left: ' + global_cal:'tries',
        '&7Hex 0-9 A-F, no dupes',
        hist_line(0),
        hist_line(1),
        hist_line(2),
        note,
        '&7key XXXX  cancel'
    )
);

show_cal(pc, note) -> (
    pc_scale(pc, 1);
    stage = global_cal:'stage';
    if(
        stage == 1, show_cal_sync(pc, note),
        stage == 2, show_cal_freq(pc, note),
        show_cal_key(pc, note)
    )
);

// ---------- calibration logic ----------
// Stage 1: a random node. Often forced DOWN so there is something to fix.
new_sync_round() -> (
    n = pick_node();
    if(rand(1) < 0.6, global_satellite:n = false);
    global_cal:'node' = n
);

sync_expected() -> (
    n = global_cal:'node';
    if(global_satellite:n, 'skip', 'reboot ' + n)
);

// Stage 2: new hidden frequency.
new_target() -> (
    global_cal:'target' = 100 + floor(rand(900));
    global_cal:'left' = 9;
    global_cal:'last' = 0;
    global_cal:'sig' = 0
);

// Stage 3: 4 unique hex chars.
make_code() -> join('', slice(sort_key(split('', global_lock_chars), rand(1)), 0, 4));

new_code() -> (
    global_cal:'code' = make_code();
    global_cal:'tries' = 7;
    global_cal:'hist' = []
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

cal_sync(pc, input) -> (
    expected = sync_expected();
    if(
        lower(input) == lower(expected), (
            n = global_cal:'node';
            if(!global_satellite:n, (
                reboot_node(n);
                if(global_cal:'round' >= 3, drop_neighbor(n))
            ));
            r = global_cal:'round' + 1;
            global_cal:'round' = r;
            if(
                r > global_cal:'rounds', (
                    for(global_nodes, global_satellite:_ = true);
                    global_cal:'stage' = 2;
                    new_target();
                    log_add('sync ok');
                    show_cal(pc, '&aSync complete')
                ),
                (
                    new_sync_round();
                    show_cal(pc, '&aOK: ' + expected)
                )
            )
        ),
        (
            global_cal:'round' = 1;
            new_sync_round();
            log_add('sync fail');
            show_cal(pc, '&cWrong. Restart')
        )
    )
);

cal_freq(pc, cmd, arg) -> (
    n = number(arg);
    if(
        cmd != 'scan', show_cal(pc, '&cUse: scan <MHz>'),
        !n || n < 100 || n > 999, show_cal(pc, '&cRange 100-999'),
        (
            diff = abs(n - global_cal:'target');
            sig = max(0, 100 - round(diff * 100 / 300));
            global_cal:'last' = n;
            global_cal:'sig' = sig;
            global_cal:'left' = global_cal:'left' - 1;
            if(
                diff <= 3, (
                    global_cal:'stage' = 3;
                    new_code();
                    log_add('freq lock');
                    show_cal(pc, '&aCarrier locked')
                ),
                global_cal:'left' <= 0, (
                    new_target();
                    log_add('freq lost');
                    show_cal(pc, '&cSignal lost. Retry')
                ),
                show_cal(pc, if(sig > 80, '&aHOT', sig > 50, '&eWARM', '&9COLD'))
            )
        )
    )
);

// Mastermind feedback: E = right char right place, N = right char wrong place.
cal_key(pc, cmd, arg) -> (
    guess = upper(arg);
    code = global_cal:'code';
    valid = length(guess) == 4;
    for(split('', guess), if((global_lock_chars ~ _) == null, valid = false));
    if(
        cmd != 'key', show_cal(pc, '&cUse: key XXXX'),
        !valid, show_cal(pc, '&cNeed 4 hex chars'),
        (
            g = split('', guess);
            c = split('', code);
            exact = 0;
            near = 0;
            for(range(4),
                if(g:_ == c:_, exact += 1,
                    if((code ~ g:_) != null, near += 1)
                )
            );
            if(
                exact == 4, (
                    global_cal:'active' = false;
                    global_cal_done = true;
                    log_add('key ok');
                    show_coords(pc)
                ),
                (
                    put(global_cal:'hist', null, '&f' + guess + ' &a' + exact + 'E &e' + near + 'N');
                    global_cal:'tries' = global_cal:'tries' - 1;
                    if(global_cal:'tries' <= 0, (
                        new_code();
                        log_add('key reset');
                        show_cal(pc, '&cKey reset')
                    ), show_cal(pc, '&7E=exact N=near'))
                )
            )
        )
    )
);

answer_cal(pc, input, cmd, arg) -> (
    stage = global_cal:'stage';
    if(
        stage == 1, cal_sync(pc, input),
        stage == 2, cal_freq(pc, cmd, arg),
        cal_key(pc, cmd, arg)
    )
);

// ---------- commands ----------
set_node(pc, node, state) -> (
    n = upper(node);
    if(
        !has(global_satellite, n), show_status(pc, '&cNode must be A-F'),
        state != 'on' && state != 'off', show_status(pc, '&cState: on or off'),
        (
            global_satellite:n = (state == 'on');
            log_add('node ' + n + if(state == 'on', ' up', ' down'));
            show_status(pc, '&7' + n + ' set ' + if(state == 'on', '&aUP', '&cDOWN'))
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
            global_cal_done = false;
            log_add('calib drift');
            start_cal(pc)
        ),
        start_cal(pc)
    )
);

matrix_off(pc) -> pc_color(pc, '#55FF55');

// ---------- events ----------
handle_event('pc_boot', _(args) -> (
    pc = args:0;
    if(!is_aeterna(pc), return());
    log_add('boot');
    show_boot(pc)
));

handle_event('pc_progress_done', _(args) -> (
    [pc, label] = args;
    if(!is_aeterna(pc), return());
    if(
        label == global_boot_label, show_status(pc, ''),
        label == global_check_label, (
            log_add('sat check');
            show_report(pc)
        )
    )
));

handle_event('pc_input', _(args) -> (
    [pc, input, who] = args;
    if(!is_aeterna(pc), return());
    words = split(' ', input);
    cmd = lower(words:0);
    arg1 = if(length(words) > 1, words:1, '');
    arg2 = if(length(words) > 2, words:2, '');
    if(
        // While calibrating, input goes to the game only.
        global_cal:'active' && global_cal_pc == pc, (
            if(
                cmd == 'cancel', (
                    global_cal:'active' = false;
                    log_add('cal abort');
                    show_status(pc, '&7Calib cancelled')
                ),
                answer_cal(pc, input, cmd, arg1)
            )
        ),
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
));
