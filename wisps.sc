__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'spawn <kind> <preset>' -> 'cmd_spawn_preset',
        'rgb <kind> <r> <g> <b>' -> 'cmd_spawn_rgb',
        'random' -> 'cmd_random',
        'clear' -> 'cmd_clear'
    },
    'arguments' -> {
        'kind' -> {'type' -> 'string', 'suggest' -> ['wisp', 'wasp']},
        'preset' -> {'type' -> 'string', 'suggest' -> ['yellow', 'cyan', 'crimson', 'emerald', 'purple', 'orange', 'pink', 'white']},
        'r' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0},
        'g' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0},
        'b' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0}
    },
    'command_permission' -> 'ops'
};

global_spirits = {};

is_free(p) -> (
    b = str(block(p));
    b == 'air' || b == 'cave_air' || b == 'void_air' || b == 'light' || b == 'short_grass' || b == 'tall_grass' || b == 'fern'
);

get_preset_rgb(name) -> (
    nm = lower(name);
    if(nm == 'yellow', [1.0, 0.85, 0.05],
       nm == 'cyan', [0.1, 0.9, 1.0],
       nm == 'crimson', [1.0, 0.08, 0.12],
       nm == 'emerald', [0.15, 1.0, 0.3],
       nm == 'purple', [0.75, 0.15, 1.0],
       nm == 'orange', [1.0, 0.45, 0.05],
       nm == 'pink', [1.0, 0.35, 0.75],
       nm == 'white', [0.95, 0.98, 1.0],
       null)
);

set_spirit_light(uid, new_pos) -> (
    data = global_spirits:uid;
    if(!data, return());
    old_l = data:'light';
    np = [floor(new_pos:0), floor(new_pos:1), floor(new_pos:2)];
    if(old_l != null && old_l != np,
        if(block(old_l) == 'light', set(old_l, 'air'))
    );
    if(air(np) || block(np) == 'light',
        set(np, 'light[level=14]');
        data:'light' = np,
        data:'light' = null
    )
);

clear_spirit_light(data) -> (
    if(data && data:'light' != null,
        if(block(data:'light') == 'light', set(data:'light', 'air'))
    )
);

spawn_spirit(kind, p_pos, r, g, b) -> (
    ent = spawn('interaction', p_pos, '{width:1.15f,height:1.15f,response:1b}');
    if(!ent, return(null));
    uid = ent~'uuid';
    global_spirits:uid = {
        'ent' -> ent,
        'kind' -> kind,
        'col' -> [r, g, b],
        'hp' -> if(kind == 'wasp', 40, 20),
        'owner' -> null,
        'prey' -> null,
        'ai_state' -> 'idle', // idle, observing, darting, fleeing
        'ai_timer' -> 0,
        'aim_pos' -> null,
        'light' -> null,
        'vel' -> [0.0, 0.0, 0.0],
        'dart_vel' -> [0.0, 0.0, 0.0], // Импульс для рывков
        'phase' -> rand(360),
        'goal' -> [p_pos:0 + (rand(12.0) - 6.0), p_pos:1 + 0.8, p_pos:2 + (rand(12.0) - 6.0)]
    };
    set_spirit_light(uid, p_pos);
    sound(if(kind == 'wasp', 'entity.warden.emerge', 'entity.allay.ambient'), p_pos, 1.0, if(kind == 'wasp', 0.6, 1.4), 'player');
    ent
);

cmd_spawn_preset(kind, preset) -> (
    p = player();
    if(!p, return());
    if(kind != 'wisp' && kind != 'wasp',
        print(p, format('#FF5555 Укажи тип: wisp или wasp'));
        return()
    );
    rgb = get_preset_rgb(preset);
    if(!rgb,
        print(p, format('#FF5555 Доступны: yellow, cyan, crimson, emerald, purple, orange, pink, white'));
        return()
    );
    c = pos(p);
    l = p~'look';
    spawn_spirit(kind, [c:0 + l:0*2.5, c:1 + 1.5, c:2 + l:2*2.5], rgb:0, rgb:1, rgb:2);
    print(p, format('#72EFDD Заспавнен: ', '#FFFFFF ' + kind + ' (' + preset + ')'))
);

cmd_spawn_rgb(kind, r, g, b) -> (
    p = player();
    if(!p, return());
    if(kind != 'wisp' && kind != 'wasp',
        print(p, format('#FF5555 Укажи тип: wisp или wasp'));
        return()
    );
    c = pos(p);
    l = p~'look';
    spawn_spirit(kind, [c:0 + l:0*2.5, c:1 + 1.5, c:2 + l:2*2.5], r, g, b);
    print(p, format('#72EFDD Заспавнен: ', '#FFFFFF ' + kind + ' (' + r + ', ' + g + ', ' + b + ')'))
);

cmd_random() -> (
    p = player();
    if(!p, return());
    c = pos(p);
    l = p~'look';
    kind = if(rand(2) == 0, 'wisp', 'wasp');
    presets = ['yellow', 'cyan', 'crimson', 'emerald', 'purple', 'orange', 'pink', 'white'];
    rgb = get_preset_rgb(presets:(rand(length(presets))));
    spawn_spirit(kind, [c:0 + l:0*2.5, c:1 + 1.5, c:2 + l:2*2.5], rgb:0, rgb:1, rgb:2);
    print(p, format('#FFD166 Природный дух: ', '#FFFFFF ' + kind))
);

cmd_clear() -> (
    p = player();
    cnt = length(global_spirits);
    for(pairs(global_spirits),
        data = _:1;
        clear_spirit_light(data);
        if(data:'ent' && !data:'ent'~'removed', modify(data:'ent', 'remove'))
    );
    global_spirits = {};
    if(p, print(p, format('#72EFDD Удалено духов: ', '#FFFFFF ' + cnt)))
);

spawn_hit_particles(prey, tp) -> (
    is_clanker = query(prey, 'has_scoreboard_tag', 'clanker');
    center = [tp:0, tp:1 + 1.0, tp:2];
    if(is_clanker,
        sound('compsystem:server_ambient', center, 0.9, 1.6, 'player');
        sound('block.anvil.land', center, 0.5, 1.9, 'player');
        particle('electric_spark', center, 25, 0.4, 0.5, 0.4, 0.25);
        loop(5,
            ang = rand(360);
            spd = 0.2 + rand(0.25);
            vx = cos(ang) * spd;
            vz = sin(ang) * spd;
            vy = 0.2 + rand(0.25);
            loop(8, st = _;
                schedule(st + 1, _(outer(center), outer(vx), outer(vz), outer(vy), outer(st)) -> (
                    px = center:0 + vx * (st + 1);
                    py = center:1 + vy * (st + 1) - (st * st) * 0.03;
                    pz = center:2 + vz * (st + 1);
                    particle('electric_spark', [px, py, pz], 2, 0.05, 0.05, 0.05, 0.05)
                ))
            )
        ),
        sound('entity.player.attack.crit', center, 1.1, 0.6, 'player');
        sound('block.bone_block.break', center, 1.1, 0.7, 'player');
        particle('dust{color:[0.85,0.02,0.02],scale:1.5}', center, 20, 0.35, 0.45, 0.35, 0.05);
        particle('block{block_state:"minecraft:redstone_block"}', center, 12, 0.35, 0.45, 0.35, 0.18);
        loop(6,
            ang = rand(360);
            spd = 0.18 + rand(0.22);
            vx = cos(ang) * spd;
            vz = sin(ang) * spd;
            vy = 0.22 + rand(0.22);
            loop(9, st = _;
                schedule(st + 1, _(outer(center), outer(vx), outer(vz), outer(vy), outer(st)) -> (
                    px = center:0 + vx * (st + 1);
                    py = center:1 + vy * (st + 1) - (st * st) * 0.035;
                    pz = center:2 + vz * (st + 1);
                    particle('dust{color:[0.85,0.02,0.02],scale:1.3}', [px, py, pz], 2, 0.04, 0.04, 0.04, 0.01)
                ))
            )
        )
    )
);

// ОБНОВЛЕННЫЙ ВИЗУАЛ: Плотная светящаяся сфера (без огня)
render_spirit_sphere(c, col, kind, t) -> (
    r = col:0;
    g = col:1;
    b = col:2;
    cy = c:1 + 0.58;
    
    // Пульсация размера
    pulse = sin(t * 6) * 0.05;
    rad = if(kind == 'wasp', 0.62 + pulse, 0.55 + pulse);
    p_scale = if(kind == 'wasp', 2.0, 1.8);
    
    // Внешняя оболочка (цветная пыль)
    shell_cmd = 'dust{color:[' + r + ',' + g + ',' + b + '],scale:' + p_scale + '}';

    loop(24, i = _;
        y = 1.0 - (i / 23.0) * 2.0;
        r_y = sqrt(max(0.0, 1.0 - y * y));
        theta = i * 137.508 + t * 4; // Медленное вращение
        px = c:0 + cos(theta) * r_y * rad;
        py = cy + y * rad;
        pz = c:2 + sin(theta) * r_y * rad;
        particle(shell_cmd, [px, py, pz], 1, 0.01, 0.01, 0.01, 0)
    );

    // Внутреннее яркое ядро (glow)
    particle('glow', [c:0, cy, c:2], 2, 0.1, 0.1, 0.1, 0);
    particle('dust{color:[' + min(1.0, r + 0.4) + ',' + min(1.0, g + 0.4) + ',' + min(1.0, b + 0.4) + '],scale:1.5}', [c:0, cy, c:2], 1, 0.15, 0.15, 0.15, 0);

    if(kind == 'wasp',
        // Осы: агрессивная черная аура и искры
        if(t % 4 == 0, particle('dust{color:[0.05,0.05,0.05],scale:1.2}', [c:0, cy, c:2], 2, 0.2, 0.2, 0.2, 0.01));
        if(t % 8 == 0, particle('electric_spark', [c:0, cy, c:2], 1, 0.3, 0.3, 0.3, 0.05)),
        // Виспы: редкие искорки энда
        if(t % 15 == 0, particle('end_rod', [c:0, cy, c:2], 1, 0.1, 0.1, 0.1, 0))
    )
);

draw_beam(p1, p2, col, is_aim) -> (
    r = col:0;
    g = col:1;
    b = col:2;
    steps = if(is_aim, 10, 14);
    sc = if(is_aim, 0.85, 1.45);
    loop(steps + 1, i = _;
        prog = i / steps;
        wobble = if(is_aim, 0.02, 0.09);
        bx = p1:0 + (p2:0 - p1:0) * prog + sin(prog * 360 + tick_time() * 32) * wobble;
        by = p1:1 + (p2:1 - p1:1) * prog;
        bz = p1:2 + (p2:2 - p1:2) * prog + cos(prog * 360 + tick_time() * 32) * wobble;
        // Яркий луч
        particle('dust{color:[' + r + ',' + g + ',' + b + '],scale:' + sc + '}', [bx, by, bz], 1, 0.01, 0.01, 0.01, 0);
        if(!is_aim && i % 3 == 0,
            particle('dust{color:[0.95,0.05,0.05],scale:0.95}', [bx, by, bz], 1, 0.02, 0.02, 0.02, 0)
        )
    )
);

// Импульсное движение для эффекта "рывков"
steer_move(ent, data, target_pos, max_spd, turn_rate) -> (
    c = pos(ent);
    vel = data:'vel';
    dart = data:'dart_vel';
    
    dx = target_pos:0 - c:0;
    dy = target_pos:1 - c:1;
    dz = target_pos:2 - c:2;
    dist = max(0.05, sqrt(dx^2 + dy^2 + dz^2));
    
    des_x = (dx / dist) * max_spd + dart:0;
    des_y = (dy / dist) * max_spd + dart:1;
    des_z = (dz / dist) * max_spd + dart:2;

    vx = vel:0 * (1.0 - turn_rate) + des_x * turn_rate;
    vy = vel:1 * (1.0 - turn_rate) + des_y * turn_rate;
    vz = vel:2 * (1.0 - turn_rate) + des_z * turn_rate;

    // Затухание импульса рывка
    data:'dart_vel' = [dart:0 * 0.85, dart:1 * 0.85, dart:2 * 0.85];

    nx = c:0 + vx;
    ny = c:1 + vy;
    nz = c:2 + vz;

    if(!is_free([nx, ny + 0.4, nz]),
        vx = -vx * 0.7;
        vz = -vz * 0.7;
        vy = 0.16;
        nx = c:0 + vx;
        ny = c:1 + vy;
        nz = c:2 + vz
    );
    data:'vel' = [vx, vy, vz];
    if(is_free([nx, ny, nz]), modify(ent, 'pos', [nx, ny, nz]))
);

// Новое поведение Wisp в стиле VotV
tick_wisp(ent, data, c, t) -> (
    ph = data:'phase';
    state = data:'ai_state';
    
    // Звуки
    if(t % 44 == 0 && rand(3) == 0, sound('block.amethyst_block.chime', c, 0.45, 1.35 + rand(0.4), 'player'));
    if(state == 'observing' && t % 15 == 0, sound('block.note_block.bit', c, 0.3, 2.0, 'player'));

    owner = if(data:'owner', player(data:'owner'), null);
    
    // Логика для прирученных
    if(owner && !owner~'removed',
        op = pos(owner);
        // Прирученный висп летает вокруг игрока, иногда делает рывки
        if(t % 60 == 0, data:'dart_vel' = [rand(0.8)-0.4, rand(0.4)-0.2, rand(0.8)-0.4]);
        
        ang = t * 5 + ph;
        tx = op:0 + cos(ang) * 2.2 + sin(ang * 2) * 0.6;
        ty = op:1 + 1.65 + sin(t * 4 + ph) * 0.55;
        tz = op:2 + sin(ang) * 2.2 + cos(ang * 2) * 0.6;
        steer_move(ent, data, [tx, ty, tz], 0.45, 0.15);

        if(t % 40 == 0,
            has_bad = query(owner, 'effect', 'poison') != null || query(owner, 'effect', 'darkness') != null || query(owner, 'effect', 'weakness') != null;
            if(has_bad || 14 > owner~'health',
                modify(owner, 'effect', 'poison', 0);
                modify(owner, 'effect', 'darkness', 0);
                modify(owner, 'effect', 'regeneration', 60, 1, false, false);
                particle('heart', [c:0, c:1 + 1.0, c:2], 5, 0.3, 0.3, 0.3, 0.02);
                sound('entity.allay.item_thrown', c, 0.8, 1.5, 'player')
            )
        );
        return()
    );

    near_p = first(entity_area('player', c, [12, 8, 12]), _~'gamemode_id' != 3);
    
    // Машина состояний (Хаотичное поведение VotV)
    if(state == 'idle' && near_p && t % 100 == 0,
        data:'ai_state' = 'observing';
        data:'ai_timer' = t + 60 + rand(60); // Смотрит 3-6 секунд
        return()
    );
    
    if(state == 'observing',
        if(!near_p,
            data:'ai_state' = 'idle'
        , 
            np = pos(near_p);
            // Зависает на месте, слегка покачиваясь и "смотря" на игрока
            tx = c:0 + sin(t * 2) * 0.3;
            ty = c:1 + sin(t * 3) * 0.2;
            tz = c:2 + cos(t * 2) * 0.3;
            steer_move(ent, data, [tx, ty, tz], 0.1, 0.1);
            
            if(t >= data:'ai_timer',
                data:'ai_state' = 'darting';
                data:'ai_timer' = t + 30;
                // Делает резкий рывок в сторону
                data:'dart_vel' = [rand(1.5)-0.75, rand(0.8)-0.2, rand(1.5)-0.75];
                sound('entity.bat.takeoff', c, 0.5, 2.0, 'player');
                return()
            )
        );
        return()
    );

    if(state == 'darting',
        if(t >= data:'ai_timer', data:'ai_state' = 'idle');
        steer_move(ent, data, c, 0.2, 0.05); // Импульс уже в dart_vel
        return()
    );

    // Свободный полет (если рядом никого нет)
    gp = data:'goal';
    dist_g = sqrt((gp:0 - c:0)^2 + (gp:1 - c:1)^2 + (gp:2 - c:2)^2);
    if(t % 60 == 0 || 1.6 > dist_g,
        gx = c:0 + (rand(16.0) - 8.0);
        gz = c:2 + (rand(16.0) - 8.0);
        gy = top('motion', floor(gx), floor(gz)) + 1.6 + rand(1.8);
        data:'goal' = [gx, gy, gz];
        gp = data:'goal'
    );
    
    // Плавное покачивание
    wave_pos = [gp:0 + sin(t * 3 + ph) * 2.0, gp:1 + sin(t * 4 + ph) * 0.8, gp:2 + cos(t * 3 + ph) * 2.0];
    steer_move(ent, data, wave_pos, 0.35, 0.15);
);

tick_wasp(ent, data, c, col, t) -> (
    state = data:'ai_state';
    prey = data:'prey';
    if(prey && (prey~'removed' || 0 >= prey~'health' || (prey~'type' == 'player' && (prey~'gamemode_id' == 1 || prey~'gamemode_id' == 3))),
        prey = null;
        data:'prey' = null;
        if(state == 'grabbing' || state == 'aiming', data:'ai_state' = 'idle')
    );

    if(state == 'cooldown',
        if(t >= data:'ai_timer', data:'ai_state' = 'idle');
        // Хаотичное бегство после атаки
        steer_move(ent, data, [c:0 + sin(t * 5) * 4.0, c:1 + 1.0, c:2 + cos(t * 5) * 4.0], 0.35, 0.2);
        return()
    );

    if(state == 'aiming',
        if(!prey,
            data:'ai_state' = 'idle';
            return()
        );
        pp = pos(prey);
        aim = data:'aim_pos';
        aim = [aim:0 * 0.65 + pp:0 * 0.35, aim:1 * 0.65 + (pp:1 + 0.9) * 0.35, aim:2 * 0.65 + pp:2 * 0.35];
        data:'aim_pos' = aim;
        draw_beam([c:0, c:1 + 0.58, c:2], aim, col, true);
        
        // Зависает на месте во время прицеливания (как турель)
        steer_move(ent, data, c, 0.1, 0.1);
        
        if(t % 3 == 0, sound('block.note_block.hat', c, 0.9, 0.8 + (12 - (data:'ai_timer' - t)) * 0.1, 'player'));

        if(t >= data:'ai_timer',
            hit_dist = sqrt((pp:0 - aim:0)^2 + ((pp:1 + 0.9) - aim:1)^2 + (pp:2 - aim:2)^2);
            if(1.8 >= hit_dist,
                data:'ai_state' = 'grabbing';
                sound('entity.warden.sonic_boom', c, 0.9, 1.5, 'player'),
                data:'ai_state' = 'cooldown';
                data:'ai_timer' = t + 32;
                data:'prey' = null;
                draw_beam([c:0, c:1 + 0.58, c:2], aim, col, false);
                particle('electric_spark', aim, 20, 0.3, 0.3, 0.3, 0.2);
                sound('block.fire.extinguish', aim, 0.9, 1.4, 'player');
                data:'dart_vel' = [-(aim:0 - c:0) * 0.4, 0.2, -(aim:2 - c:2) * 0.4] // Отлетает назад
            )
        );
        return()
    );

    if(state == 'grabbing' && prey,
        pp = pos(prey);
        hold_x = c:0 + (pp:0 - c:0) * 0.85;
        hold_z = c:2 + (pp:2 - c:2) * 0.85;
        hold_y = c:1 - 0.35 + sin(t * 18) * 0.15;
        dist_p = sqrt((pp:0 - c:0)^2 + (pp:1 - c:1)^2 + (pp:2 - c:2)^2);
        if(dist_p > 7.5,
            data:'prey' = null;
            data:'ai_state' = 'idle',
            modify(prey, 'pos', [hold_x, hold_y, hold_z]);
            modify(prey, 'motion', [0, 0.04, 0]);
            modify(prey, 'effect', 'slow_falling', 20, 0, false, false);
            draw_beam([c:0, c:1 + 0.58, c:2], [hold_x, hold_y + 1.0, hold_z], col, false);

            if(t % 20 == 0,
                spawn_hit_particles(prey, [hold_x, hold_y, hold_z]);
                modify(prey, 'health', prey~'health' - 4.5)
            )
        );
        return()
    );

    if(t % 30 == 0, sound('entity.bee.loop_aggressive', c, 0.4, 0.5, 'player'));
    cand = first(entity_area('living', c, [8.0, 6.0, 8.0]),
        et = _~'type';
        et != 'interaction' && et != 'armor_stand' && !(et == 'player' && (_~'gamemode_id' == 1 || _~'gamemode_id' == 3))
    );
    if(cand,
        data:'prey' = cand;
        data:'ai_state' = 'aiming';
        data:'ai_timer' = t + 15;
        cp = pos(cand);
        cm = cand~'motion';
        data:'aim_pos' = [cp:0 + cm:0 * 4, cp:1 + 0.9, cp:2 + cm:2 * 4];
        sound('entity.guardian.attack', c, 0.9, 1.3, 'player');
        return()
    );

    near_target = first(entity_area('living', c, [14, 7, 14]),
        et = _~'type';
        et != 'interaction' && et != 'armor_stand' && !(et == 'player' && (_~'gamemode_id' == 1 || _~'gamemode_id' == 3))
    );
    if(near_target,
        ntp = pos(near_target);
        steer_move(ent, data, [ntp:0, ntp:1 + 1.4, ntp:2], 0.48, 0.25);
        return()
    );

    // Бесцельное патрулирование
    gp = data:'goal';
    dist_g = sqrt((gp:0 - c:0)^2 + (gp:1 - c:1)^2 + (gp:2 - c:2)^2);
    if(t % 45 == 0 || 1.5 > dist_g,
        gx = c:0 + (rand(16.0) - 8.0);
        gz = c:2 + (rand(16.0) - 8.0);
        gy = top('motion', floor(gx), floor(gz)) + 1.6;
        data:'goal' = [gx, gy, gz];
        gp = data:'goal'
    );
    steer_move(ent, data, gp, 0.38, 0.22)
);

__on_tick() -> (
    t = tick_time();
    if(t % 2 != 0 || length(global_spirits) == 0, return());
    for(pairs(copy(global_spirits)), pair = _;
        uid = pair:0;
        data = pair:1;
        ent = data:'ent';
        if(!ent || ent~'removed' || 0 >= data:'hp',
            clear_spirit_light(data);
            delete(global_spirits, uid),
            c = pos(ent);
            kind = data:'kind';
            col = data:'col';
            render_spirit_sphere(c, col, kind, t);
            if(t % 6 == 0, set_spirit_light(uid, [c:0, c:1 + 0.5, c:2]));
            if(kind == 'wisp', tick_wisp(ent, data, c, t), tick_wasp(ent, data, c, col, t))
        )
    )
);

__on_player_interacts_with_entity(p, e, h) -> (
    uid = e~'uuid';
    if(!has(global_spirits, uid), return());
    data = global_spirits:uid;
    if(data:'kind' == 'wisp',
        it = p~'holds';
        c = pos(e);
        if(it && it:0 == 'glass_bottle',
            sl = if(h == 'mainhand', p~'selected_slot', 40);
            if(p~'gamemode_id' != 1,
                if(it:1 > 1, inventory_set(p, sl, it:1 - 1, it:0, it:2), inventory_set(p, sl, 0))
            );
            run('give ' + p~'name' + ' minecraft:potion[minecraft:custom_name={"text":"Светящаяся пыльца Виспа","color":"aqua","italic":false},minecraft:potion_contents={custom_color:65535,custom_effects:[{id:"minecraft:night_vision",duration:1200,amplifier:0},{id:"minecraft:glowing",duration:600,amplifier:0}]}] 1');
            data:'vel' = [0.0, 0.45, 0.0];
            data:'dart_vel' = [0.0, 0.0, 0.0];
            particle('glow', [c:0, c:1 + 0.6, c:2], 15, 0.3, 0.3, 0.3, 0.05);
            sound('entity.allay.item_given', c, 1.0, 1.5, 'player');
            return('cancel')
        );
        if(it && (it:0 == 'glow_berries' || it:0 == 'dandelion' || it:0 == 'poppy' || it:0 == 'allium' || it:0 == 'azure_bluet' || it:0 == 'cornflower'),
            data:'owner' = p~'name';
            if(p~'gamemode_id' != 1,
                sl = if(h == 'mainhand', p~'selected_slot', 40);
                inventory_set(p, sl, it:1 - 1, it:0, it:2)
            );
            particle('heart', [c:0, c:1 + 1.0, c:2], 10, 0.4, 0.4, 0.4, 0.03);
            sound('entity.allay.item_given', c, 1.0, 1.3, 'player');
            modify(p, 'effect', 'regeneration', 100, 1, false, false),
            particle('heart', [c:0, c:1 + 0.9, c:2], 4, 0.3, 0.3, 0.3, 0.02);
            sound('entity.allay.ambient', c, 1.0, 1.5, 'player');
            modify(p, 'effect', 'regeneration', 60, 0, false, false)
        );
        return('cancel')
    )
);

__on_player_attacks_entity(p, e) -> (
    uid = e~'uuid';
    if(!has(global_spirits, uid), return());
    data = global_spirits:uid;
    c = pos(e);
    data:'hp' = data:'hp' - 8;
    col = data:'col';
    particle('dust{color:[' + col:0 + ',' + col:1 + ',' + col:2 + '],scale:2.0}', [c:0, c:1 + 0.5, c:2], 20, 0.4, 0.4, 0.4, 0.1);
    sound('entity.vex.hurt', c, 1.0, if(data:'kind' == 'wasp', 0.6, 1.4), 'player');
    if(data:'kind' == 'wasp' && (data:'prey' || data:'ai_state' == 'aiming'),
        data:'prey' = null;
        data:'ai_state' = 'cooldown';
        data:'ai_timer' = tick_time() + 30;
        sound('block.chain.break', c, 1.0, 1.2, 'player')
    );
    if(0 >= data:'hp',
        clear_spirit_light(data);
        delete(global_spirits, uid);
        particle('explosion', [c:0, c:1 + 0.5, c:2], 3, 0.3, 0.3, 0.3, 0.05);
        sound('entity.vex.death', c, 1.0, 0.8, 'player');
        modify(e, 'remove')
    );
    return('cancel')
);
