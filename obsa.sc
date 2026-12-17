// Aeterna Freax Enterprise — mock observatory diagnostics
// Requires: Carpet + CompSystem 2.2.0
// Load:    /script load aeterna_freax_mock_servers global
// Install: /aeterna_freax_mock_servers install <monitor_pos>
// Remove:  /aeterna_freax_mock_servers remove <monitor_pos>
// Test:    ops.service <A-F> <on|off>
// Check:   sd.check
//
// Demo only: satellite service states are simulated in this Scarpet script.
// The real CompSystem server devices are not created or controlled here.

__config() -> {
    'scope' -> 'global',
    'commands' -> {
        'install <pos>' -> _(pos) -> pc_set_os(pos, 'aeterna_freax'),
        'remove <pos>' -> _(pos) -> pc_set_os(pos, null)
    }
};

// Mock satellite service availability. D starts offline for testing.
global_satellite = {
    'A' -> true,
    'B' -> true,
    'C' -> true,
    'D' -> false,
    'E' -> true,
    'F' -> true
};

is_aeterna(pc) -> pc_info(pc):'os' == 'aeterna_freax';

all_satellite_online() ->
    global_satellite:'A' && global_satellite:'B' && global_satellite:'C' &&
    global_satellite:'D' && global_satellite:'E' && global_satellite:'F';

// Compact two-node rows keep every visible line inside the monitor frame.
satellite_pair_line(a, b) ->
    '&7  ' + a + ': ' + if(global_satellite:a, '&aUP', '&cDOWN') +
    '  ' + b + ': ' + if(global_satellite:b, '&aUP', '&cDOWN');

show_maintenance(pc) -> (
    pc_scale(pc, 1);
    online = 0;
    for(['A', 'B', 'C', 'D', 'E', 'F'], if(global_satellite:_, online += 1));
    pc_screen(pc,
        '&bAETERNA FREAX',
        '&cSYSTEM LOCKED',
        '',
        '&7aet.obs.systems.',
        '&7 satellite.service',
        satellite_pair_line('A', 'B'),
        satellite_pair_line('C', 'D'),
        satellite_pair_line('E', 'F'),
        '',
        '&eONLINE: ' + online + '/6',
        '&eRun sd.check'
    )
);

show_desktop(pc) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        '&bAETERNA FREAX',
        '&7OBSERVATORY',
        '',
        '&aSYSTEM: ONLINE',
        '&aSAT LINK: READY',
        '',
        '&7Type help'
    )
);

show_help(pc) -> (
    pc_scale(pc, 1);
    pc_screen(pc,
        '&bAETERNA FREAX',
        '&7COMMANDS',
        '',
        '&fsd.check  - scan',
        '&fstatus    - status',
        '&fhelp      - commands',
        '',
        '&7Test service:',
        '&fops.service A off'
    )
);

start_mock_check(pc) -> (
    // Native scale preserves the physical monitor's vertical layout.
    pc_scale(pc, 1);
    pc_screen(pc,
        '&bAETERNA FREAX',
        '&7OBSERVATORY CHECK',
        '',
        '&7aet.obs.systems.',
        '&7 satellite.service',
        '&fRequired: 6 nodes'
    );
    // The built-in progress display wraps to the monitor's configured width.
    pc_progress(pc, 80, 'Checking nodes...')
);

show_mock_report(pc) -> (
    pc_scale(pc, 1);
    online = 0;
    for(['A', 'B', 'C', 'D', 'E', 'F'], if(global_satellite:_, online += 1));
    pc_screen(pc,
        '&bAETERNA FREAX',
        '&7SATELLITE CHECK',
        '',
        '&7aet.obs.systems.',
        '&7 satellite.service',
        satellite_pair_line('A', 'B'),
        satellite_pair_line('C', 'D'),
        satellite_pair_line('E', 'F'),
        '',
        '&eONLINE: ' + online + '/6',
        if(online == 6, '&aLINK: READY', '&cLINK: BLOCKED'),
        if(online == 6, '&aAccess granted', '&eRestore all nodes')
    )
);

show_status(pc) -> (
    if(all_satellite_online(), show_desktop(pc), show_maintenance(pc))
);

handle_event('pc_boot', _(args) -> (
    pc = args:0;
    if(!is_aeterna(pc), return());
    // Use the native 1:1 scale: scale 0.75 expands the virtual rows to 16
    // and moves the first text rows above the physical display area.
    pc_scale(pc, 1);
    pc_screen(pc,
        '&bAETERNA FREAX',
        '&7OBSERVATORY',
        '',
        '&fVerify services...'
    );
    pc_progress(pc, 60, 'Checking nodes...')
));

handle_event('pc_progress_done', _(args) -> (
    [pc, label] = args;
    if(!is_aeterna(pc) || label != 'Checking nodes...', return());
    if(all_satellite_online(), show_desktop(pc), show_mock_report(pc))
));

handle_event('pc_input', _(args) -> (
    [pc, input, who] = args;
    if(!is_aeterna(pc), return());
    words = split(' ', input);
    cmd = words:0;
    // Echo only the command name; player names and full input can exceed the line width.
    pc_print(pc, '&7> ' + cmd);
    if(
        cmd == 'help', show_help(pc),
        cmd == 'sd.check', start_mock_check(pc),
        cmd == 'status', show_status(pc),
        cmd == 'clear', pc_clear(pc),
        cmd == 'ops.service', (
            node = if(length(words) > 1, words:1, '');
            state = if(length(words) > 2, words:2, '');
            if(!has(global_satellite, node),
                pc_print(pc, '&cops.service A on'),
                if(state == 'on' || state == 'off',
                    global_satellite:node = state == 'on';
                    pc_print(pc, '&7NODE ' + node + ': ' + if(state == 'on', '&aUP', '&cDOWN'));
                    if(all_satellite_online(),
                        pc_print(pc, '&aALL NODES UP'),
                        pc_print(pc, '&cSYSTEM LOCKED')
                    ),
                    pc_print(pc, '&cUse on or off')
                )
            )
        ),
        !all_satellite_online(), (
            pc_print(pc, '&cSYSTEM LOCKED');
            pc_print(pc, '&7Run sd.check')
        ),
        pc_print(pc, '&cUnknown command')
    )
));
