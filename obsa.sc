
// Load:    /script load aeterna_freax_mock_servers global
// Install: /aeterna_freax_mock_servers install <monitor_pos>
// Remove:  /aeterna_freax_mock_servers remove <monitor_pos>
// Test:    ops.service <A-F> <on|off>
// Check:   sd.check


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

// Mock satellite availability. D starts offline for testing.
global_satellite = {
    'A' -> true,
    'B' -> true,
    'C' -> true,
    'D' -> false,
    'E' -> true,
    'F' -> true
};

// ---------- state helpers ----------
is_aeterna(pc) -> pc_info(pc):'os' == global_os;

sat_total() -> length(global_nodes);

sat_count() -> (
    n = 0;
    for(global_nodes, if(global_satellite:_, n += 1));
    n
);

all_up() -> sat_count() == sat_total();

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
        '&fops.service &7set',
        '&fclear       &7redraw',
        '&fhelp        &7list',
        global_rule,
        '&7Example:',
        '&fops.service D on'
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
        cmd == '',            show_status(pc, ''),
        cmd == 'help',        show_help(pc),
        cmd == 'status',      show_status(pc, ''),
        cmd == 'clear',       show_status(pc, ''),
        cmd == 'sd.check',    start_check(pc),
        cmd == 'ops.service', set_node(pc, arg1, arg2),
        show_status(pc, '&cUnknown: ' + cmd)
    )
));
