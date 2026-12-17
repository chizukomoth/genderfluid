
// Load:    /script load aeterna_freax_mock_servers global
// Install: /aeterna_freax_mock_servers install <monitor_pos>
// Remove:  /aeterna_freax_mock_servers remove <monitor_pos>
// Check:   sd.check
// Coords:  copy coords   (calibration: answer y/n per round)
// Test:    ops.service <A-F> <on|off>   (not listed in help)
//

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
// Calibration is a short game: each round shows one node.
//   node DOWN -> correct answer "y" (reboot it, it comes back UP)
//   node UP   -> correct answer "n" (leave it alone)
// A wrong answer restarts the whole calibration.
global_cal = {'active' -> false, 'round' -> 1, 'total' -> 4, 'node' -> 'A'};
global_cal_pc = '';

// ---------- state helpers ----------
is_aeterna(pc) -> pc_info(pc):'os' == global_os;

sat_total() -> length(global_nodes);

sat_count() -> (
    n = 0;
    for(global_nodes, if(global_satellite:_, n += 1));
    n
);

all_up() -> sat_count() == sat_total();

pick_node() -> (
    i = floor(rand(length(global_nodes)));
    global_nodes:i
);

reboot_node(n) -> global_satellite:n = true;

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
        '&fObservatory starting',
        ''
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
        '&fclear       &7redraw',
        '&fhelp        &7list',
        global_rule,
        '&7y  reboot DOWN node',
        '&7n  leave UP node'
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

// ---------- calibration screens ----------
show_cal(pc, note) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('CALIBRATION'),
        global_rule,
        '&fRound ' + global_cal:'round' + '/' + global_cal:'total',
        '&eReboot ' + global_cal:'node' + '? (y/n)',
        sat_pair('A', 'B'),
        sat_pair('C', 'D'),
        sat_pair('E', 'F'),
        global_rule,
        note,
        '&7y/n answer   cancel'
    )
);

show_coords(pc) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        screen_head('COORDS'),
        global_rule,
        '&a&lCOORDS COPIED',
        '',
        '&fX ' + global_island:0 + '  Y ' + global_island:1 + '  Z ' + global_island:2,
        '',
        '&7Saved to clipboard',
        global_rule,
        '&7Type &fstatus &7to exit'
    )
);

start_cal(pc) -> (
    global_cal_pc = pc;
    global_cal:'active' = true;
    global_cal:'round' = 1;
    global_cal:'node' = pick_node();
    show_cal(pc, '&7Calibration started')
);

// Next round, or finish after the last one.
next_cal(pc, done, correct) -> (
    r = global_cal:'round' + 1;
    global_cal:'round' = r;
    if(
        r > global_cal:'total', (
            global_cal:'active' = false;
            show_coords(pc)
        ),
        (
            global_cal:'node' = pick_node();
            show_cal(pc, '&a' + done + if(correct == 'y', ' rebooted', ' left alone'))
        )
    )
);

answer_cal(pc, cmd) -> (
    node = global_cal:'node';
    correct = if(global_satellite:node, 'n', 'y');
    if(
        cmd != 'y' && cmd != 'n', show_cal(pc, '&cAnswer y or n'),
        cmd != correct, (
            global_cal:'round' = 1;
            global_cal:'node' = pick_node();
            show_cal(pc, '&cWrong. Restart')
        ),
        (
            if(correct == 'y', reboot_node(node));
            next_cal(pc, node, correct)
        )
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
            show_status(pc, '&7' + n + ' set ' + if(state == 'on', '&aUP', '&cDOWN'))
        )
    )
);

// ---------- events ----------
handle_event('pc_boot', _(args) -> (
    pc = args:0;
    if(!is_aeterna(pc), return());
    show_boot(pc)
));

handle_event('pc_progress_done', _(args) -> (
    [pc, label] = args;
    if(!is_aeterna(pc), return());
    if(
        label == global_boot_label, show_status(pc, ''),
        label == global_check_label, show_report(pc)
    )
));

handle_event('pc_input', _(args) -> (
    [pc, input, who] = args;
    if(!is_aeterna(pc), return());
    words = split(' ', input);
    cmd = words:0;
    arg1 = if(length(words) > 1, words:1, '');
    arg2 = if(length(words) > 2, words:2, '');
    if(
        // While calibrating, input goes to the game only.
        global_cal:'active' && global_cal_pc == pc, (
            if(
                cmd == 'cancel', (
                    global_cal:'active' = false;
                    show_status(pc, '&7Calib cancelled')
                ),
                answer_cal(pc, cmd)
            )
        ),
        cmd == '',            show_status(pc, ''),
        cmd == 'help',        show_help(pc),
        cmd == 'status',      show_status(pc, ''),
        cmd == 'clear',       show_status(pc, ''),
        cmd == 'sd.check',    start_check(pc),
        cmd == 'copy',        if(arg1 == 'coords', start_cal(pc), show_status(pc, '&cUsage: copy coords')),
        cmd == 'ops.service', set_node(pc, arg1, arg2),
        show_status(pc, '&cUnknown: ' + cmd)
    )
));
