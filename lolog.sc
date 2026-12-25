__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'infect <target>' -> 'cmd_infect',
        'cure <target>' -> 'cmd_cure',
        'list' -> 'cmd_list'
    },
    'arguments' -> {
        'target' -> {'type' -> 'string'}
    },
    'command_permission' -> 'ops'
};

global_infected = {};

infect_player(p) -> (
    if(!p, return());
    n = p~'name';
    run('skin set mojang Lolog_youtube ' + n);
    run('lp user ' + n + ' parent add lolog');
    run('tag ' + n + ' add lolog');
    put(global_infected, p~'uuid', n);
    sound('entity.warden.spawn', pos(p), 1.5, 0.6, 'player');
    particle('sculk_soul', pos(p) + [0, 1, 0], 30, 0.5, 0.8, 0.5, 0.05);
);

cmd_infect(target) -> (
    p = player(target);
    if(!p, (
        if(player(), print(player(), '§cИгрок не в сети.'));
        return();
    ));
    infect_player(p);
    if(player(), print(player(), '§aЗаражён: ' + target));
);

cmd_cure(target) -> (
    p = player(target);
    n = if(p, p~'name', target);
    run('lp user ' + n + ' parent remove lolog');
    run('tag ' + n + ' remove lolog');
    if(p, delete(global_infected, p~'uuid'));
    if(player(), print(player(), '§aВылечен: ' + n));
);

cmd_list() -> (
    if(!player(), return());
    print(player(), '§eЗаражённые:');
    for(pairs(global_infected), print(player(), '§7- §f' + _:1));
);

__on_tick() -> (
    if(tick_time() % 20 != 0, return());
    infected = entity_selector('@a[tag=lolog]');
    if(length(infected) == 0, return());
    for(infected, (
        ip = _;
        ipos = pos(ip);
        around = entity_area('player', ipos, [3, 3, 3]);
        for(around, (
            p = _;
            if(p != ip && !query(p, 'has_scoreboard_tag', 'lolog'), (
                if(rand(100) < 30, (
                    infect_player(p);
                ));
            ));
        ));
    ));
);
