__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'cmd_info',
        'radius <r>' -> 'cmd_radius',
        'hunger <h>' -> 'cmd_hunger',
        'max_hunger <h>' -> 'cmd_max_hunger',
        'mouth' -> 'cmd_set_mouth',
        'toggle' -> 'cmd_toggle',
        'pull <speed>' -> 'cmd_pull',
        'release' -> 'cmd_release'
    },
    'arguments' -> {
        'r' -> {'type' -> 'int', 'min' -> 5, 'max' -> 200},
        'h' -> {'type' -> 'int', 'min' -> 0, 'max' -> 10000},
        'speed' -> {'type' -> 'float', 'min' -> 0.1, 'max' -> 5.0}
    },
    'command_permission' -> 'ops'
};

global_cfg = {
    'hunger' -> 100,
    'max_hunger' -> 100,
    'radius' -> 22,
    'mouth' -> [-804.22, 92.72, 480.08],
    'pull_speed' -> 0.6,
    'decay' -> true
};
global_grab = {'name' -> null, 'timer' -> 0};
global_last_sound = 0;

// --- КОМАНДЫ ---
cmd_info() -> (
    p = player();
    if(!p, return());
    print(p, format('#55FFFF === СКАЛК-МОНСТР ==='));
    print(p, format('#AAAAAA Голод: ', if(global_cfg:'hunger' < 20, '#FF5555 ', '#55FF55 ') + global_cfg:'hunger' + ' / ' + global_cfg:'max_hunger'));
    print(p, format('#AAAAAA Радиус: ', '#FFFFFF ' + global_cfg:'radius'));
    print(p, format('#AAAAAA Пасть (X Y Z): ', '#FFFFFF ' + global_cfg:'mouth'));
    print(p, format('#AAAAAA Скорость притяжения: ', '#FFFFFF ' + global_cfg:'pull_speed'));
    print(p, format('#AAAAAA Уменьшение голода: ', if(global_cfg:'decay', '#55FF55 ВКЛ', '#FF5555 ВЫКЛ')));
    print(p, format('#AAAAAA Захвачен: ', if(global_grab:'name', '#FF5555 ' + global_grab:'name', '#55FF55 Никого')));
);

cmd_radius(r) -> (
    p = player();
    global_cfg:'radius' = r;
    if(p, print(p, format('#55FFFF Радиус установлен на ', '#FFFFFF ' + r)))
);

cmd_hunger(h) -> (
    p = player();
    global_cfg:'hunger' = h;
    if(p, print(p, format('#55FFFF Голод установлен на ', '#FFFFFF ' + h)))
);

cmd_max_hunger(h) -> (
    p = player();
    global_cfg:'max_hunger' = h;
    if(global_cfg:'hunger' > h, global_cfg:'hunger' = h);
    if(p, print(p, format('#55FFFF Макс. голод установлен на ', '#FFFFFF ' + h)))
);

cmd_set_mouth() -> (
    p = player();
    if(p, 
        global_cfg:'mouth' = pos(p);
        print(p, format('#55FFFF Пасть монстра перемещена на ', '#FFFFFF ' + global_cfg:'mouth'))
    )
);

cmd_toggle() -> (
    p = player();
    global_cfg:'decay' = !global_cfg:'decay';
    if(p, print(p, format('#55FFFF Уменьшение голода: ', if(global_cfg:'decay', '#55FF55 ВКЛ', '#FF5555 ВЫКЛ'))))
);

cmd_pull(speed) -> (
    p = player();
    global_cfg:'pull_speed' = speed;
    if(p, print(p, format('#55FFFF Скорость притяжения: ', '#FFFFFF ' + speed)))
);

cmd_release() -> (
    p = player();
    if(global_grab:'name',
        grabbed_p = player(global_grab:'name');
        if(grabbed_p, 
            modify(grabbed_p, 'effect', 'blindness', 0);
            modify(grabbed_p, 'effect', 'slowness', 0);
            modify(grabbed_p, 'effect', 'darkness', 0);
            modify(grabbed_p, 'effect', 'resistance', 0);
        );
        global_grab:'name' = null;
        global_grab:'timer' = 0;
        if(p, print(p, format('#55FFFF [Скалк] Игрок принудительно отпущен.')));
    ,
        if(p, print(p, format('#55FFFF [Скалк] Никто не схвачен.')));
    )
);

// --- ВИЗУАЛ ---
draw_tentacles(p1, p2, t, offset) -> (
    dx = p2:0 - p1:0;
    dy = p2:1 - p1:1;
    dz = p2:2 - p1:2;
    
    loop(15, i = _;
        prog = i / 14;
        wobble_x = sin(prog * 180 + t * 20 + offset) * 1.5 * (1 - prog);
        wobble_z = cos(prog * 180 + t * 20 + offset) * 1.5 * (1 - prog);
        wobble_y = sin(prog * 90 + t * 15 + offset) * 1.0 * (1 - prog);
        
        px = p1:0 + dx * prog + wobble_x;
        py = p1:1 + dy * prog + wobble_y;
        pz = p1:2 + dz * prog + wobble_z;
        
        particle('dust{color:[0.1,0.4,0.2],scale:3.0}', [px, py, pz], 1, 0, 0, 0, 0);
        particle('sculk_soul', [px, py, pz], 1, 0.1, 0.1, 0.1, 0);
    )
);

// --- ОСНОВНОЙ ЦИКЛ ---
__on_tick() -> (
    t = tick_time();
    mouth = global_cfg:'mouth';
    radius = global_cfg:'radius';
    
    if(global_cfg:'decay' && t % 20 == 0,
        global_cfg:'hunger' = max(0, global_cfg:'hunger' - 1);
    );

    // Просьбы о еде
    if(global_cfg:'hunger' < 40 && t % 20 == 0,
        players_near = entity_area('player', mouth, [radius, 30, radius]);
        for(players_near,
            nm = _~'name';
            if(nm == 'shlapagalovy' || rand(3) == 0,
                txt = if(rand(2) == 0, '#55FFFF [Скалк] Голод...', '#55FFFF [Скалк] Дай... мне... еды...');
                display_title(_, 'actionbar', format(txt), 0, 40, 5)
            )
        )
    );

    // Пожирание мобов (ТОЛЬКО МОБЫ)
    if(t % 2 == 0,
        targets = entity_area('living', mouth, [radius, radius, radius]);
        if(targets,
            for(targets,
                e = _;
                if(e && !e~'removed',
                    typ = e~'type';
                    if(typ != 'villager' && typ != 'player' && typ != 'warden',
                        epos = pos(e);
                        if(epos,
                            dx = mouth:0 - epos:0;
                            dy = mouth:1 - epos:1;
                            dz = mouth:2 - epos:2;
                            dist = sqrt(dx^2 + dy^2 + dz^2);
                            
                            if(dist < 4.0,
                                if(rand(10) < 8,
                                    particle('sculk_soul', epos, 15, 0.5, 0.5, 0.5, 0.1);
                                    particle('dust{color:[0.1,0.2,0.1],scale:2.0}', epos, 20, 0.4, 0.4, 0.4, 0.05);
                                    particle('sculk_charge{roll:' + rand(6.28) + '}', epos, 10, 0.3, 0.3, 0.3, 0);
                                    sound('entity.generic.eat', mouth, 1.0, 1.2);
                                    sound('entity.warden.sonic_boom', mouth, 0.5, 2.0);
                                    
                                    modify(e, 'remove');
                                    global_cfg:'hunger' = min(global_cfg:'max_hunger', global_cfg:'hunger' + 10);
                                ,
                                    modify(e, 'motion', [dx/dist * 1.5, 1.5, dz/dist * 1.5]);
                                    sound('entity.witch.laugh', epos, 1, 0.5);
                                    particle('sculk_charge_pop', epos, 5, 0.2, 0.2, 0.2, 0);
                                )
                            ,
                                pull_str = global_cfg:'pull_speed' + rand(0.4);
                                modify(e, 'motion', [dx/dist * pull_str, dy/dist * pull_str, dz/dist * pull_str]);
                                if(rand(5) == 0, particle('sculk_charge_pop', epos, 1, 0.2, 0.2, 0.2, 0));
                            )
                        )
                    )
                )
            )
        )
    );

    // Странные дергания
    if(t % 40 == 0 && rand(100) < 15,
        sound('minecraft:entity.warden.ambient', mouth, 2.0, 0.5);
        particle('sculk_soul', mouth, 20, 2, 2, 2, 0.1);
        loop(3,
            roll_angle = rand(6.28);
            particle('sculk_charge{roll:' + roll_angle + '}', [mouth:0 + rand(2.0)-1.0, mouth:1 + rand(2.0)-1.0, mouth:2 + rand(2.0)-1.0], 1, 0, 0, 0, 0)
        );
    );

    // --- ЗАХВАТ ИГРОКА ---
    grabbed_name = global_grab:'name';
    
    if(grabbed_name, (
        grabbed_p = player(grabbed_name);
        
        // Условие отпускания (ВСЕГДА ПРОВЕРЯЕТСЯ)
        if(!grabbed_p || grabbed_p~'removed' || t > global_grab:'timer' || global_cfg:'hunger' >= 20 || grabbed_p~'gamemode_id' == 1 || grabbed_p~'gamemode_id' == 3, (
            if(grabbed_p && !grabbed_p~'removed', (
                modify(grabbed_p, 'effect', 'blindness', 0);
                modify(grabbed_p, 'effect', 'slowness', 0);
                modify(grabbed_p, 'effect', 'darkness', 0);
                modify(grabbed_p, 'effect', 'resistance', 0);
                
                // Откидываем
                modify(grabbed_p, 'motion', [rand(2.0)-1.0, 0.8, rand(2.0)-1.0]);
                modify(grabbed_p, 'effect', 'slow_falling', 60, 0, false, false);
                sound('entity.warden.roar', pos(grabbed_p), 1.0, 1.0);
                
                run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_2 ambient @a -804.22 92.72 480.08 2 1 1');
                run('execute in minecraft:overworld run shake @a 0.4 20');
            ));
            global_grab:'name' = null;
            global_grab:'timer' = 0;
        ), (
            // Держим игрока
            gpos = pos(grabbed_p);
            if(gpos, (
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
                modify(grabbed_p, 'effect', 'resistance', 20, 4, false, false);
                modify(grabbed_p, 'effect', 'slow_falling', 20, 0, false, false);
                
                if(dist > 3.5,
                    modify(grabbed_p, 'motion', [dx/dist * 0.5, dy/dist * 0.4, dz/dist * 0.5]);
                ,
                    modify(grabbed_p, 'motion', [sin(t * 0.1) * 0.1, 0.1, cos(t * 0.1) * 0.1]);
                );
                
                if(t % 20 == 0,
                    run('execute in minecraft:overworld run playsound minecraft:entity.warden.heartbeat master @a -802 90 479 0.5 1 0.1');
                    run('execute in minecraft:overworld run shake @a 0.15 10');
                )
            ))
        ))
    ), (
        // Попытка схватить
        if(global_cfg:'hunger' < 20 && t % 20 == 0, (
            near = entity_area('player', mouth, [radius, radius, radius]);
            if(near, (
                target = near:(rand(length(near)));
                global_grab:'name' = target~'name';
                global_grab:'timer' = t + 100; // 5 секунд
                run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_1 master @a -804.22 92.72 480.08 15 0.8 1');
                run('execute in minecraft:overworld run shake @a 1 100');
            ))
        ))
    ));

    // Реакция на вибрации
    if(t % 15 == 0 && global_cfg:'hunger' >= 20,
        near_players = entity_area('player', mouth, [radius, radius, radius]);
        if(near_players,
            for(near_players,
                p = _;
                if(p && !p~'removed',
                    motion = p~'motion';
                    speed = sqrt(motion:0^2 + motion:1^2 + motion:2^2);
                    if(!p~'sneaking' && speed > 0.08,
                        if(t > global_last_sound + 120,
                            global_last_sound = t;
                            run('execute in minecraft:overworld run playsound aeterna:aeterna.howling_2 ambient @a -804.22 92.72 480.08 2 1 1');
                            run('execute in minecraft:overworld run shake @a 0.4 20');
                            particle('sculk_charge_pop', pos(p), 10, 0.5, 0.5, 0.5, 0.1);
                        ,
                            run('execute in minecraft:overworld run playsound minecraft:entity.warden.heartbeat master @a -802 90 479 0.5 1 0.1');
                            run('execute in minecraft:overworld run shake @a 0.15 10');
                        )
                    )
                )
            )
        )
    );
);
