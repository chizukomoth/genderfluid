__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'grab' -> 'cmd_grab',
        'release' -> 'cmd_release',
        'release_all' -> 'cmd_release_all'
    },
    'command_permission' -> 'ops'
};

global_puppets = {};
global_puppet_targets = {};

cmd_grab() -> (
    p = player();
    if(!p, return());
    
    e = query(p, 'trace', 25, 'entities');
    if(!e, (print(p, '§cВы никого не видите перед собой.'); return()));
    if(e == p, (print(p, '§cНельзя взять под контроль самого себя.'); return()));
    
    if(has(global_puppet_targets, e~'uuid'),
        (print(p, '§cЭтот объект уже является марионеткой.'); return());
    );
    
    target_name = if(e~'type' == 'player', e~'name', e~'type');
    
    global_puppets:(p~'name') = e~'uuid';
    global_puppet_targets:(e~'uuid') = p~'name';
    
    if(e~'type' != 'player',
        modify(e, 'nbt_merge', '{NoAI:1b,Silent:1b}');
    ,
        modify(e, 'effect', 'blindness', 999999, 0, false, false);
        modify(e, 'effect', 'slowness', 999999, 255, false, false);
        modify(e, 'effect', 'jump_boost', 999999, 128, false, false);
    );
    
    print(p, '§aВы взяли под контроль: ' + target_name);
    display_title(p, 'actionbar', format('c [МАРИОНЕТКА] ', 'w Вы контролируете: ', 'e ' + target_name), 0, 40, 5);
);

cmd_release() -> (
    p = player();
    if(!p, return());
    
    uuid = global_puppets:(p~'name');
    if(!uuid, (print(p, '§cВы никого не контролируете.'); return()));
    
    e = entity(uuid);
    if(e, (
        delete(global_puppet_targets, uuid);
        if(e~'type' != 'player',
            modify(e, 'nbt_merge', '{NoAI:0b,Silent:0b}');
        ,
            run('effect clear ' + e~'name' + ' blindness');
            run('effect clear ' + e~'name' + ' slowness');
            run('effect clear ' + e~'name' + ' jump_boost');
        );
        print(p, '§aВы отпустили ' + if(e~'type' == 'player', e~'name', e~'type'));
    ));
    delete(global_puppets, p~'name');
);

cmd_release_all() -> (
    p = player();
    if(!p, return());
    
    for(global_puppets, ctrl_name = _; uuid = global_puppets:ctrl_name;
        e = entity(uuid);
        if(e,
            if(e~'type' != 'player',
                modify(e, 'nbt_merge', '{NoAI:0b,Silent:0b}');
            ,
                run('effect clear ' + e~'name' + ' blindness');
                run('effect clear ' + e~'name' + ' slowness');
                run('effect clear ' + e~'name' + ' jump_boost');
            );
        );
        delete(global_puppet_targets, uuid);
    );
    global_puppets = {};
    print(p, '§aВсе марионетки отпущены.');
);

__on_tick() -> (
    for(global_puppets, ctrl_name = _; uuid = global_puppets:ctrl_name;
        p = player(ctrl_name);
        e = entity(uuid);
        
        if(!p || !e || e~'removed',
            if(p, delete(global_puppets, p~'name'));
            delete(global_puppet_targets, uuid);
            continue();
        );
        
        if(p~'dimension' != e~'dimension',
            run('execute in ' + p~'dimension' + ' run tp ' + e~'uuid' + ' ' + pos(p):0 + ' ' + pos(p):1 + ' ' + pos(p):2);
        );
        
        c_pos = pos(p);
        l = p~'look';
        d = max(0.1, sqrt(l:0^2 + l:2^2));
        
        tx = c_pos:0 + l:0/d * 2.0;
        ty = c_pos:1 + 0.5;
        tz = c_pos:2 + l:2/d * 2.0;
        
        modify(e, 'pos', [tx, ty, tz]);
        modify(e, 'look', [p~'yaw', p~'pitch']);
        modify(e, 'motion', [0, 0, 0]);
    );
);

__on_player_uses_item(p, it, h) -> (
    if(has(global_puppet_targets, p~'uuid'), return('cancel'));
);

__on_player_attacks_entity(p, e) -> (
    if(has(global_puppet_targets, p~'uuid'), return('cancel'));
);

__on_player_breaks_block(p, pos) -> (
    if(has(global_puppet_targets, p~'uuid'), return('cancel'));
);

__on_player_places_block(p, it, h, pos) -> (
    if(has(global_puppet_targets, p~'uuid'), return('cancel'));
);

__on_player_swings_hand(p, h) -> (
    if(has(global_puppet_targets, p~'uuid'), return('cancel'));
);

__on_player_jumps(p) -> (
    if(has(global_puppet_targets, p~'uuid'), return('cancel'));
);
