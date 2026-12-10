__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'spawn <kind> <r> <g> <b>' -> 'cmd_spawn',
        'random' -> 'cmd_random',
        'clear' -> 'cmd_clear'
    },
    'arguments' -> {
        'kind' -> {'type' -> 'string', 'suggest' -> ['wisp', 'wasp']},
        'r' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0, 'suggest' -> [0.2, 0.9, 1.0]},
        'g' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0, 'suggest' -> [0.1, 0.8, 1.0]},
        'b' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0, 'suggest' -> [0.1, 0.5, 1.0]}
    },
    'command_permission' -> 'ops'
};

global_spirits = {};

set_spirit_light(uid, new_pos) -> (
    data = global_spirits:uid;
    if(!data, return());
    old_l = data:'light';
    np = [floor(new_pos:0), floor(new_pos:1), floor(new_pos:2)];
    if(old_l != null && old_l != np,
        if(block(old_l) == 'light', set(old_l, 'air'))
    );
    if(air(np),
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
    ent = spawn('interaction', p_pos, '{width:1.1f,height:1.1f,response:1b}');
    if(!ent, return(null));
    uid = ent~'uuid';
    global_spirits:uid = {
        'ent' -> ent,
        'kind' -> kind,
        'col' -> [r, g, b],
        'hp' -> if(kind == 'wasp', 40, 20),
        'owner' -> null,
        'prey' -> null,
        'grab_t' -> 0,
        'light' -> null,
        'dir' -> [rand(2.0) - 1.0, 0.0, rand(2.0) - 1.0]
    };
    set_spirit_light(uid, p_pos);
    sound(if(kind == 'wasp', 'entity.warden.emerge', 'entity.allay.ambient'), p_pos, 1.0, if(kind == 'wasp', 0.6, 1.4), 'player');
    ent
);

cmd_spawn(kind, r, g, b) -> (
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
    r = floor(rand(100)) / 100;
    g = floor(rand(100)) / 100;
    b = floor(rand(100)) / 100;
    spawn_spirit(kind, [c:0 + l:0*2.5, c:1 + 1.5, c:2 + l:2*2.5], r, g, b);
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
render_spirit_body(c, col, kind, t) -> (
    r = col:0;
    g = col:1;
    b = col:2;
    center = [c:0, c:1 + 0.55, c:2];
    scale = if(kind == 'wasp', 2.4 + sin(t * 25) * 0.25, 2.1 + sin(t * 12) * 0.15);
    particle('dust{color:[' + r + ',' + g + ',' + b + '],scale:' + scale + '}', center, 14, 0.32, 0.32, 0.32, 0.01);
    if(kind == 'wasp',
        particle('dust{color:[0.05,0.05,0.05],scale:1.5}', center, 5, 0.22, 0.22, 0.22, 0.01);
        if(t % 6 == 0, particle('electric_spark', center, 2, 0.35, 0.35, 0.35, 0.05)),
        particle('end_rod', center, 1, 0.15, 0.15, 0.15, 0.005);
        if(t % 10 == 0, particle('spore_blossom_air', center, 2, 0.3, 0.3, 0.3, 0.01))
    )
);

draw_beam(p1, p2, col) -> (
    r = col:0;
    g = col:1;
    b = col:2;
    steps = 12;
    loop(steps + 1, i = _;
        prog = i / steps;
        bx = p1:0 + (p2:0 - p1:0) * prog + sin(prog * 360 + tick_time() * 30) * 0.08;
        by = p1:1 + (p2:1 - p1:1) * prog;
        bz = p1:2 + (p2:2 - p1:2) * prog + cos(prog * 360 + tick_time() * 30) * 0.08;
        particle('dust{color:[' + r + ',' + g + ',' + b + '],scale:1.3}', [bx, by, bz], 1, 0.02, 0.02, 0.02, 0);
        if(i % 3 == 0, particle('dust{color:[0.9,0.05,0.05],scale:0.9}', [bx, by, bz], 1, 0.03, 0.03, 0.03, 0))
    )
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
            render_spirit_body(c, col, kind, t);

            if(t % 6 == 0, set_spirit_light(uid, [c:0, c:1 + 0.5, c:2]));

            if(kind == 'wisp',
                if(t % 40 == 0 && rand(3) == 0,
                    sound('block.amethyst_block.chime', c, 0.45, 1.3 + rand(0.4), 'player')
                );
                owner = if(data:'owner', player(data:'owner'), null);
                if(owner && !owner~'removed',
                    op = pos(owner);
                    ang = t * 6;
                    tx = op:0 + cos(ang) * 1.6;
                    ty = op:1 + 1.6 + sin(t * 10) * 0.25;
                    tz = op:2 + sin(ang) * 1.6;
                    modify(ent, 'pos', [c:0 + (tx - c:0)*0.15, c:1 + (ty - c:1)*0.15, c:2 + (tz - c:2)*0.15]),
                    near_p = first(entity_area('player', c, [6, 4, 6]), _~'gamemode_id' != 3);
                    if(near_p,
                        np = pos(near_p);
                        ang = t * 5;
                        tx = np:0 + cos(ang) * 2.2;
                        ty = np:1 + 1.5 + sin(t * 8) * 0.3;
                        tz = np:2 + sin(ang) * 2.2;
                        modify(ent, 'pos', [c:0 + (tx - c:0)*0.08, c:1 + (ty - c:1)*0.08, c:2 + (tz - c:2)*0.08]),
                        dir = data:'dir';
                        if(t % 50 == 0, data:'dir' = [rand(2.0) - 1.0, (rand(1.0) - 0.5)*0.4, rand(2.0) - 1.0]);
                        nx = c:0 + dir:0 * 0.08;
                        ny = c:1 + sin(t * 6) * 0.04;
                        nz = c:2 + dir:2 * 0.08;
                        if(air([nx, ny, nz]) && !air([nx, ny - 3.5, nz]),
                            modify(ent, 'pos', [nx, ny, nz]),
                            data:'dir' = [-dir:0, 0.1, -dir:2]
                        )
                    )
                ),

                prey = data:'prey';
                if(prey && (prey~'removed' || 0 >= prey~'health' || (prey~'type' == 'player' && (prey~'gamemode_id' == 1 || prey~'gamemode_id' == 3))),
                    prey = null;
                    data:'prey' = null
                );

                if(!prey,
                    prey = first(entity_area('living', c, [4.5, 4.0, 4.5]),
                        et = _~'type';
                        et != 'interaction' && et != 'armor_stand' && !(et == 'player' && (_~'gamemode_id' == 1 || _~'gamemode_id' == 3))
                    );
                    if(prey,
                        data:'prey' = prey;
                        data:'grab_t' = t;
                        sound('entity.warden.sonic_boom', c, 0.9, 1.5, 'player')
                    )
                );

                if(prey,
                    pp = pos(prey);
                    hold_x = c:0 + (pp:0 - c:0) * 0.85;
                    hold_z = c:2 + (pp:2 - c:2) * 0.85;
                    hold_y = c:1 - 0.4 + sin(t * 18) * 0.15;
                    dist_p = sqrt((pp:0 - c:0)^2 + (pp:1 - c:1)^2 + (pp:2 - c:2)^2);
                    if(dist_p > 7.5,
                        data:'prey' = null,
                        modify(prey, 'pos', [hold_x, hold_y, hold_z]);
                        modify(prey, 'motion', [0, 0.04, 0]);
                        modify(prey, 'effect', 'slow_falling', 20, 0, false, false);
                        draw_beam([c:0, c:1 + 0.55, c:2], [hold_x, hold_y + 1.0, hold_z], col);

                        if(t % 20 == 0,
                            spawn_hit_particles(prey, [hold_x, hold_y, hold_z]);
                            pname = if(prey~'type' == 'player', prey~'name', prey~'uuid');
                            run('damage ' + pname + ' 4.5 minecraft:magic')
                        )
                    ),
                    if(t % 30 == 0, sound('entity.bee.loop_aggressive', c, 0.4, 0.5, 'player'));
                    near_target = first(entity_area('living', c, [10, 6, 10]),
                        et = _~'type';
                        et != 'interaction' && et != 'armor_stand' && !(et == 'player' && (_~'gamemode_id' == 1 || _~'gamemode_id' == 3))
                    );
                    if(near_target,
                        ntp = pos(near_target);
                        dx = ntp:0 - c:0;
                        dy = (ntp:1 + 1.2) - c:1;
                        dz = ntp:2 - c:2;
                        d = max(0.1, sqrt(dx^2 + dy^2 + dz^2));
                        modify(ent, 'pos', [c:0 + dx/d * 0.14, c:1 + dy/d * 0.14, c:2 + dz/d * 0.14]),
                        dir = data:'dir';
                        if(t % 40 == 0, data:'dir' = [rand(2.0) - 1.0, 0.0, rand(2.0) - 1.0]);
                        nx = c:0 + dir:0 * 0.1;
                        nz = c:2 + dir:2 * 0.1;
                        if(air([nx, c:1, nz]) && !air([nx, c:1 - 4.0, nz]),
                            modify(ent, 'pos', [nx, c:1 + sin(t * 10)*0.05, nz]),
                            data:'dir' = [-dir:0, 0.0, -dir:2]
                        )
                    )
                )
            )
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
        if(it && (it:0 == 'glow_berries' || it:0 == 'dandelion' || it:0 == 'poppy' || it:0 == 'allium' || it:0 == 'azure_bluet' || it:0 == 'cornflower'),
            data:'owner' = p~'name';
            if(p~'gamemode_id' != 1,
                sl = if(h == 'mainhand', p~'selected_slot', 40);
                inventory_set(p, sl, it:1 - 1, it:0, it:2)
            );
            particle('heart', [c:0, c:1 + 1.0, c:2], 10, 0.4, 0.4, 0.4, 0.03);
            sound('entity.allay.item_given', c, 1.0, 1.3, 'player');
            modify(p, 'effect', 'regeneration', 100, 1, false, false);
            display_title(p, 'actionbar', format('#72EFDD Висп полюбил вас и теперь следует рядом!'), 0, 35, 5),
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
    if(data:'kind' == 'wasp' && data:'prey',
        data:'prey' = null;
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
