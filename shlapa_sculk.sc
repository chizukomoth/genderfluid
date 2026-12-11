__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

global_sculk = {
    'hunger' -> 100,
    'max_hunger' -> 100,
    'mouth' -> [-804.22, 92.72, 480.08],
    'grabbed' -> null,
    'grab_timer' -> 0,
    'last_howl' -> 0
};

draw_tentacles(p1, p2, t) -> (
    dx = p2:0 - p1:0;
    dy = p2:1 - p1:1;
    dz = p2:2 - p1:2;
    for(range(12,
        prog = _ / 11;
        wobble_x = sin(prog * 180 + t * 15) * 0.8 * (1 - prog);
        wobble_z = cos(prog * 180 + t * 15) * 0.8 * (1 - prog);
        px = p1:0 + dx * prog + wobble_x;
        py = p1:1 + dy * prog;
        pz = p1:2 + dz * prog + wobble_z;
        particle('dust{color:[0.05,0.25,0.15],scale:2.5}', [px, py, pz], 1, 0, 0, 0, 0);
        particle('sculk_soul', [px, py, pz], 1, 0, 0, 0, 0);
    ))
);

__on_tick() -> (
    t = tick_time();
    mouth = global_sculk:'mouth';
    
    if(t % 20 == 0,
        global_sculk:'hunger' = max(0, global_sculk:'hunger' - 1);
    );

    if(global_sculk:'hunger' < 35 && t % 10 == 0,
        for(player('*'),
            if(_~'name' == 'shlapagalovy' || sqrt((pos(_):0 - mouth:0)^2 + (pos(_):1 - mouth:1)^2 + (pos(_):2 - mouth:2)^2) < 40,
                display_title(_, 'actionbar', format('#55FFFF [Скалк-Монстр] Я голоден... Принесите мне мобов.'), 0, 40, 5)
            )
        )
    );

    if(t % 2 == 0,
        targets = entity_area('living', mouth, [22, 22, 22]);
        for(targets,
            typ = _~'type';
            if(typ != 'villager' && typ != 'player',
                epos = pos(_);
                dx = mouth:0 - epos:0;
                dy = mouth:1 - epos:1;
                dz = mouth:2 - epos:2;
                dist = sqrt(dx^2 + dy^2 + dz^2);
                
                if(dist < 3.0,
                    modify(_, 'remove');
                    global_sculk:'hunger' = min(global_sculk:'max_hunger', global_sculk:'hunger' + 15);
                    sound('entity.generic.eat', mouth, 1.0, 1.0);
                    sound('entity.warden.sonic_boom', mouth, 1.0, 1.5);
                    particle('sculk_soul', epos, 15, 1, 1, 1, 0.1);
                ,
                    modify(_, 'motion', [dx/dist * 0.8, dy/dist * 0.8, dz/dist * 0.8]);
                    if(dist < 10, particle('sculk_charge_pop', epos, 1, 0.2, 0.2, 0.2, 0));
                )
            )
        )
    );

    if(global_sculk:'hunger' < 15,
        if(!global_sculk:'grabbed',
            near = entity_area('player', mouth, [18, 18, 18]);
            if(near,
                target = near:0;
                global_sculk:'grabbed' = target~'name';
                global_sculk:'grab_timer' = t + 120;
                run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_1 master @a -804.22 92.72 480.08 15 0.8 1');
                run('execute in minecraft:overworld run shake @a 1 100');
            )
        ,
            grabbed_p = player(global_sculk:'grabbed');
            if(!grabbed_p || t > global_sculk:'grab_timer',
                if(grabbed_p,
                    modify(grabbed_p, 'effect', 'blindness', 0);
                    modify(grabbed_p, 'effect', 'slowness', 0);
                    run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_2 ambient @a -804.22 92.72 480.08 2 1 1');
                    run('execute in minecraft:overworld run shake @a 0.4 20');
                );
                global_sculk:'grabbed' = null;
            ,
                gpos = pos(grabbed_p);
                dx = mouth:0 - gpos:0;
                dy = mouth:1 - gpos:1;
                dz = mouth:2 - gpos:2;
                dist = sqrt(dx^2 + dy^2 + dz^2);
                
                draw_tentacles(mouth, gpos, t);
                
                modify(grabbed_p, 'effect', 'blindness', 20, 0, false, false);
                modify(grabbed_p, 'effect', 'slowness', 20, 5, false, false);
                modify(grabbed_p, 'effect', 'darkness', 20, 0, false, false);
                
                if(dist > 4.0,
                    modify(grabbed_p, 'motion', [dx/dist * 0.6, dy/dist * 0.4, dz/dist * 0.6]);
                ,
                    modify(grabbed_p, 'motion', [0, 0.1, 0]);
                );
                
                if(t % 20 == 0,
                    run('execute in minecraft:overworld run playsound minecraft:entity.warden.heartbeat master @a -802 90 479 0.5 1 0.1');
                    run('execute in minecraft:overworld run shake @a 0.15 10');
                )
            )
        )
    );

    if(t % 15 == 0 && global_sculk:'hunger' >= 15,
        near_players = entity_area('player', mouth, [25, 25, 25]);
        for(near_players,
            motion = _~'motion';
            speed = sqrt(motion:0^2 + motion:1^2 + motion:2^2);
            if(!_~'sneaking' && speed > 0.08,
                if(t > global_sculk:'last_howl' + 100,
                    global_sculk:'last_howl' = t;
                    run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_2 ambient @a -804.22 92.72 480.08 2 1 1');
                    run('execute in minecraft:overworld run shake @a 0.4 20');
                ,
                    run('execute in minecraft:overworld run playsound minecraft:entity.warden.heartbeat master @a -802 90 479 0.5 1 0.1');
                    run('execute in minecraft:overworld run shake @a 0.15 10');
                )
            )
        )
    );
);
