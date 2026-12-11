__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'radius <r>' -> 'cmd_set_radius'
    },
    'arguments' -> {
        'r' -> {'type' -> 'int', 'min' -> 5, 'max' -> 100}
    },
    'command_permission' -> 'ops'
};

global_cfg = {
    'hunger' -> 100,
    'max_hunger' -> 100,
    'radius' -> 22,
    'mouth' -> [-804.22, 92.72, 480.08],
    'grabbed' -> null,
    'grab_timer' -> 0,
    'last_sound' -> 0,
    'twitch' -> 0
};

cmd_set_radius(r) -> (
    p = player();
    global_cfg:'radius' = r;
    if(p, print(p, format('#55FFFF [Скалк-Монстр] Радиус охоты изменен на ', '#FFFFFF ' + r)));
);

draw_tentacles(p1, p2, t, offset) -> (
    dx = p2:0 - p1:0;
    dy = p2:1 - p1:1;
    dz = p2:2 - p1:2;
    
    for(range(15,
        prog = _ / 14;
        wobble_x = sin(prog * 180 + t * 20 + offset) * 1.5 * (1 - prog);
        wobble_z = cos(prog * 180 + t * 20 + offset) * 1.5 * (1 - prog);
        wobble_y = sin(prog * 90 + t * 15 + offset) * 1.0 * (1 - prog);
        
        px = p1:0 + dx * prog + wobble_x;
        py = p1:1 + dy * prog + wobble_y;
        pz = p1:2 + dz * prog + wobble_z;
        
        particle('dust{color:[0.1,0.4,0.2],scale:3.0}', [px, py, pz], 1, 0, 0, 0, 0);
        particle('sculk_soul', [px, py, pz], 1, 0.1, 0.1, 0.1, 0);
    ))
);

__on_tick() -> (
    t = tick_time();
    mouth = global_cfg:'mouth';
    radius = global_cfg:'radius';
    
    if(t % 20 == 0,
        global_cfg:'hunger' = max(0, global_cfg:'hunger' - 1);
    );

    if(global_cfg:'hunger' < 35 && t % 15 == 0,
        for(entity_area('player', mouth, [radius, 20, radius]),
            nm = _~'name';
            if(nm == 'shlapagalovy' || rand(3) == 0,
                txt = if(rand(2) == 0, '#55FFFF [Скалк-Монстр] Голод...', '#55FFFF [Скалк-Монстр] Дай... мне... еды...');
                display_title(_, 'actionbar', format(txt), 0, 40, 5)
            )
        )
    );

    if(t % 2 == 0,
        targets = entity_area('living', mouth, [radius, radius, radius]);
        for(targets,
            typ = _~'type';
            if(typ != 'villager' && typ != 'player' && typ != 'warden',
                epos = pos(_);
                dx = mouth:0 - epos:0;
                dy = mouth:1 - epos:1;
                dz = mouth:2 - epos:2;
                dist = sqrt(dx^2 + dy^2 + dz^2);
                
                if(dist < 4.0,
                    if(rand(10) < 8,
                        modify(_, 'remove');
                        global_cfg:'hunger' = min(global_cfg:'max_hunger', global_cfg:'hunger' + 8);
                        sound('entity.generic.eat', mouth, 1.0, 1.2);
                        sound('entity.warden.sonic_boom', mouth, 0.5, 2.0);
                        particle('explosion_emitter', epos, 1, 0, 0, 0, 0);
                    ,
                        modify(_, 'motion', [dx/dist * 1.5, 1.5, dz/dist * 1.5]);
                        sound('entity.witch.laugh', epos, 1, 0.5);
                    )
                ,
                    pull_str = 0.3 + rand(0.4);
                    modify(_, 'motion', [dx/dist * pull_str, dy/dist * pull_str, dz/dist * pull_str]);
                    if(rand(5) == 0, particle('sculk_charge_pop', epos, 1, 0.2, 0.2, 0.2, 0));
                )
            )
        )
    );

    if(t % 40 == 0 && rand(100) < 15,
        sound('minecraft:entity.warden.ambient', mouth, 2.0, 0.5);
        particle('sculk_soul', mouth, 20, 2, 2, 2, 0.1);
        global_cfg:'twitch' = t + 20;
    );

    if(t < global_cfg:'twitch',
        for(range(3),
            particle('sculk_charge', [mouth:0 + rand(2.0)-1.0, mouth:1 + rand(2.0)-1.0, mouth:2 + rand(2.0)-1.0], 1, 0, 0, 0, 0)
        )
    );

    if(global_cfg:'hunger' < 15,
        if(!global_cfg:'grabbed',
            near = entity_area('player', mouth, [radius, radius, radius]);
            if(near,
                target = near:(rand(length(near)));
                global_cfg:'grabbed' = target~'name';
                global_cfg:'grab_timer' = t + 140;
                run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_1 master @a -804.22 92.72 480.08 15 0.8 1');
                run('execute in minecraft:overworld run shake @a 1 100');
            )
        ,
            grabbed_p = player(global_cfg:'grabbed');
            if(!grabbed_p || t > global_cfg:'grab_timer' || grabbed_p~'gamemode_id' == 1 || grabbed_p~'gamemode_id' == 3,
                if(grabbed_p && !grabbed_p~'removed',
                    modify(grabbed_p, 'effect', 'blindness', 0);
                    modify(grabbed_p, 'effect', 'slowness', 0);
                    modify(grabbed_p, 'effect', 'darkness', 0);
                    run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_2 ambient @a -804.22 92.72 480.08 2 1 1');
                    run('execute in minecraft:overworld run shake @a 0.4 20');
                );
                global_cfg:'grabbed' = null;
            ,
                gpos = pos(grabbed_p);
                dx = mouth:0 - gpos:0;
                dy = mouth:1 - gpos:1;
                dz = mouth:2 - gpos:2;
                dist = sqrt(dx^2 + dy^2 + dz^2);
                
                draw_tentacles(mouth, gpos, t, 0);
                draw_tentacles(mouth, gpos, t, 45);
                draw_tentacles(mouth, gpos, t, 90);
                
                modify(grabbed_p, 'effect', 'blindness', 20, 0, false, false);
                modify(grabbed_p, 'effect', 'slowness', 20, 5, false, false);
                modify(grabbed_p, 'effect', 'darkness', 20, 0, false, false);
                
                if(dist > 4.0,
                    modify(grabbed_p, 'motion', [dx/dist * 0.8, dy/dist * 0.5, dz/dist * 0.8]);
                    if(rand(4) == 0, modify(grabbed_p, 'motion', [rand(2)-1, 1, rand(2)-1]));
                ,
                    modify(grabbed_p, 'motion', [0, 0.2, 0]);
                    if(t % 10 == 0, modify(grabbed_p, 'health', grabbed_p~'health' - 2));
                );
                
                if(t % 20 == 0,
                    run('execute in minecraft:overworld run playsound minecraft:entity.warden.heartbeat master @a -802 90 479 0.5 1 0.1');
                    run('execute in minecraft:overworld run shake @a 0.15 10');
                )
            )
        )
    );

    if(t % 15 == 0 && global_cfg:'hunger' >= 15,
        near_players = entity_area('player', mouth, [radius, radius, radius]);
        for(near_players,
            motion = _~'motion';
            speed = sqrt(motion:0^2 + motion:1^2 + motion:2^2);
            if(!_~'sneaking' && speed > 0.08,
                if(t > global_cfg:'last_sound' + 120,
                    global_cfg:'last_sound' = t;
                    run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_2 ambient @a -804.22 92.72 480.08 2 1 1');
                    run('execute in minecraft:overworld run shake @a 0.4 20');
                    particle('sculk_charge_pop', pos(_), 10, 0.5, 0.5, 0.5, 0.1);
                ,
                    run('execute in minecraft:overworld run playsound minecraft:entity.warden.heartbeat master @a -802 90 479 0.5 1 0.1');
                    run('execute in minecraft:overworld run shake @a 0.15 10');
                )
            )
        )
    );
);
