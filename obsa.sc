// Aeterna Freax Enterprise — mock observatory diagnostics
// Requires: Carpet + CompSystem 2.2.0
// Load:    /script load aeterna_freax_mock_servers global
// Install: /aeterna_freax_mock_servers install <monitor_pos>
// Remove:  /aeterna_freax_mock_servers remove <monitor_pos>
//
// Demo only: the displayed node states and ping times are fictional.
// This script does not create, ping, power, or modify CompSystem servers.

__config() -> {
    'scope' -> 'global',
    'commands' -> {
        'install <pos>' -> _(pos) -> pc_set_os(pos, 'aeterna_freax'),
        'remove <pos>' -> _(pos) -> pc_set_os(pos, null)
    }
};

is_aeterna(pc) -> pc_info(pc):'os' == 'aeterna_freax';

// Monitor boot: same pc_screen / pc_progress flow as the CompSystem MyOS example.
handle_event('pc_boot', _(args) -> (
    pc = args:0;
    if(!is_aeterna(pc), return());
    pc_screen(pc,
        '&bAETERNA FREAX',
        '&7OBSERVATORY',
        ''
    );
    pc_progress(pc, 60, 'Booting...');
));

handle_event('pc_progress_done', _(args) -> (
    [pc, label] = args;
    if(!is_aeterna(pc), return());
    if(label == 'Booting...', show_desktop(pc));
    if(label == 'Scanning nodes...', show_mock_report(pc));
));

show_desktop(pc) -> pc_screen(pc,
    '&bAETERNA FREAX',
    '&7OBSERVATORY',
    '',
    '&aSYSTEM: ONLINE',
    '&7Type help'
);

show_help(pc) -> pc_screen(pc,
    '&bAETERNA FREAX',
    '&7COMMANDS',
    '',
    '&fhelp     &7- list',
    '&fsd.check &7- scan',
    '&fstatus   &7- info',
    '&fclear    &7- clear'
);

start_mock_check(pc) -> (
    pc_screen(pc,
        '&bAETERNA FREAX',
        '&7OBS / NET CHECK',
        '',
        '&fResolving...',
        '&7  Satellite',
        '&7  Electrical',
        '&7  Storage'
    );
    pc_progress(pc, 80, 'Scanning nodes...');
);

// Fixed fictional results: 10 online nodes and 2 simulated timeouts.
// Indentation follows the hostname hierarchy: root, subsystem, node.
show_mock_report(pc) -> pc_screen(pc,
    '&bAETERNA FREAX',
    '&7OBS / NET CHECK',
    '',
    '&faet.obs.systems',
    '&7  satellite',
    '&7    A  &aUP&7   24ms',
    '&7    B  &aUP&7   31ms',
    '&7    C  &aUP&7   18ms',
    '&7    D  &cTIMEOUT',
    '&7    E  &aUP&7   42ms',
    '&7    F  &aUP&7   29ms',
    '&7  electrical',
    '&7    A  &aUP&7   12ms',
    '&7    B  &aUP&7   14ms',
    '&7    C  &aUP&7   11ms',
    '',
    '&faet.storage.obs',
    '&7    A  &aUP&7    8ms',
    '&7    B  &cTIMEOUT',
    '&7    C  &aUP&7   10ms',
    '',
    '&fSUMMARY',
    '&a  ONLINE: 10/12',
    '&c  WARNINGS: 2'
);

show_status(pc) -> pc_screen(pc,
    '&bAETERNA FREAX',
    '&7LOCAL STATUS',
    '',
    '&aOS: ONLINE',
    '&aTERM: ONLINE',
    '&aOBS LINK: READY'
);

handle_event('pc_input', _(args) -> (
    [pc, input, who] = args;
    if(!is_aeterna(pc), return());
    words = split(' ', input);
    cmd = words:0;
    pc_print(pc, '&7' + who + '> ' + input);
    if(
        cmd == 'help', show_help(pc),
        cmd == 'sd.check', start_mock_check(pc),
        cmd == 'status', show_status(pc),
        cmd == 'clear', pc_clear(pc),
        pc_print(pc, '&cUnknown command: ' + cmd + ' &7(Type help)')
    );
));
