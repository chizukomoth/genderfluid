__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'give_rpg_items'
    },
    'command_permission' -> 'ops'
};

global_vanish = false;
global_rad_charge = 240;
global_rad_cd = 0;
global_rad_msg = 0;
global_rad_clk = 0;
global_has_rad = false;

global_rb = {};
global_rb_t = {};
global_px = {};
global_pz = {};
global_d = {};
global_cd = {};
global_dj = {};
global_wj = {};

run('team add rb_nocol');
run('team modify rb_nocol collisionRule never');
run('bossbar add rad_bar {"text":"☢ СТАБИЛИЗАЦИЯ ИЗОТОПА","color":"green"}');
run('bossbar set rad_bar max 240');
run('bossbar set rad_bar color green');

rad_force_off(p, reason) -> (
    if(global_vanish,
        global_vanish = false;
        run('vanish off l0lzzet');
        run('bossbar set rad_bar players');
        global_rad_cd = tick_time() + 400;
        global_rad_msg = tick_time() + 40;
        c = pos(p);
        particle('ominous_spawning', [c:0, c:1 + 1, c:2], 15, 0.4, 0.4, 0.4, 0.03);
        sound('block.respawn_anchor.charge', c, 1.0, 1.5, 'player');
        if(reason == 'empty',
            modify(p, 'effect', 'glowing', 40, 0, false, false);
            display_title(p, 'actionbar', format('a [☢] ', 'r ЗАРЯД ИЗОТОПА ИСЧЕРПАН ', 'w // Охлаждение 20.0s'), 0, 45, 10),
        reason == 'unequip',
            display_title(p, 'actionbar', format('a [☢] ', 'y АМУЛЕТ УБРАН ', 'w // Стабилизация активна'), 0, 35, 10),
            display_title(p, 'actionbar', format('a [☢] ', 'w СТАБИЛИЗАТОР АКТИВЕН ', 'a // ВИДИМЫЙ'), 0, 35, 10)
        )
    )
);

rad_toggle(p) -> (
    t = tick_time();
    if(t < global_rad_clk, return());
    global_rad_clk = t + 6;
    if(p~'name' != 'l0lzzet',
        run('damage ' + p~'name' + ' 3');
        modify(p, 'effect', 'poison', 80, 1);
        modify(p, 'effect', 'nausea', 120, 0);
        sound('block.sculk_sensor.clicking', pos(p), 1, 2, 'player');
        sound('block.lava.extinguish', pos(p), 0.6, 1.5, 'player');
        particle('sculk_charge_pop', [pos(p):0, pos(p):1 + 1, pos(p):2], 20, 0.4, 0.5, 0.4, 0.08);
        display_title(p, 'actionbar', format('a [☢] ОПАСНО // ', 'w ИЗОТОП ПРИВЯЗАН К ', 'a l0lzzet'), 0, 40, 10);
        return()
    );
    if(global_vanish,
        rad_force_off(p, 'manual');
        return()
    );
    rem = global_rad_cd - t;
    if(rem <= 0 && global_rad_charge >= 40,
        global_vanish = true;
        run('vanish on l0lzzet');
        c = pos(p);
        particle('sculk_soul', [c:0, c:1 + 1, c:2], 15, 0.4, 0.4, 0.4, 0.04);
        sound('block.conduit.deactivate', c, 1.0, 1.7, 'player');
        schedule(2, _() -> if(global_vanish,
            run('bossbar set rad_bar color ' + (if(global_rad_charge > 60, 'green', 'red')));
            run('bossbar set rad_bar value ' + global_rad_charge);
            run('bossbar set rad_bar players l0lzzet')
        )),
    rem > 0,
        global_rad_msg = t + 35;
        sound('block.fire.extinguish', pos(p), 0.6, 1.8, 'player');
        display_title(p, 'actionbar', format('a [☢] ПЕРЕГРЕВ // ', 'w Охлаждение: ', 'e ' + str('%.1fs', rem/20)), 0, 35, 5),
        global_rad_msg = t + 35;
        sound('block.fire.extinguish', pos(p), 0.6, 1.8, 'player');
        display_title(p, 'actionbar', format('a [☢] НИЗКИЙ ЗАРЯД // ', 'w Восстановление: ', 'e ' + str('%d%%', floor(global_rad_charge*100/240))), 0, 35, 5)
    )
);

install_chip(p, it, h) -> (
    if(!query(p, 'has_scoreboard_tag', 'clanker'),
        run('damage ' + p~'name' + ' 2');
        particle('electric_spark', [pos(p):0, pos(p):1 + 1, pos(p):2], 15, 0.3, 0.4, 0.3, 0.1);
        display_title(p, 'actionbar', format('w Ты че, ', 'r тупой? ', 'w Зачем в себя чип пихать...'), 0, 40, 10);
        return()
    );
    m = if(str(it) ~ 'boost_chip', ['clanker_boost', 'РЫВОК'],
           str(it) ~ 'djump_chip', ['clanker_djump', 'ДВОЙНОЙ ПРЫЖОК'],
           ['clanker_wall', 'МАГНИТНЫЕ ЗАЦЕПЫ']);
    if(query(p, 'has_scoreboard_tag', m:0),
        display_title(p, 'actionbar', format('r [SYS] ERROR ', 'w // МОДУЛЬ УЖЕ УСТАНОВЛЕН'), 0, 30, 5);
        return()
    );
    run('tag ' + p~'name' + ' add ' + m:0);
    inventory_set(p, if(h == 'mainhand', p~'selected_slot', 40), it:1 - 1, it:0, it:2);
    sound('block.beacon.activate', pos(p), 1, 2, 'player');
    display_title(p, 'actionbar', format('r [SYS] ', 'w МОДУЛЬ УСТАНОВЛЕН ', 'r // ', m:1), 0, 40, 10)
);

do_parkour(p, n) -> (
    c = pos(p);
    l = p~'look';
    d = max(0.01, sqrt(l:0^2 + l:2^2));
    if(query(p, 'has_scoreboard_tag', 'clanker'),
        w = first([[0.7,0],[-0.7,0],[0,0.7],[0,-0.7]], !air(c+[_:0,0.5,_:1]) || !air(c+[_:0,1.2,_:1]));
        if(w && query(p, 'has_scoreboard_tag', 'clanker_wall') && (global_wj:n || 0) < 3,
            global_wj:n = (global_wj:n || 0) + 1;
            sound('block.anvil.place', c, 0.5, 1.8, 'player');
            particle('electric_spark', c + [w:0, 1, w:1], 15, 0.2, 0.3, 0.2, 0.1);
            modify(p, 'motion', [l:0/d*0.8 - w:0*0.6, 0.65, l:2/d*0.8 - w:1*0.6]);
            if(p~'hunger' > 4, modify(p, 'hunger', p~'hunger' - 1));
            return()
        );
        if(query(p, 'has_scoreboard_tag', 'clanker_djump') && !global_dj:n,
            global_dj:n = 1;
            sound('block.piston.extend', c, 0.8, 1.8, 'player');
            particle('end_rod', c, 15, 0.3, 0.05, 0.3, 0.08);
            modify(p, 'motion', [l:0/d*0.6, 0.68, l:2/d*0.6]);
            return()
        );
        return()
    );
    fx = l:0/d*0.85;
    fz = l:2/d*0.85;
    b1 = block(c + [fx, 0.8, fz]);
    if(!air(c + [fx, 0.8, fz]) && b1 != 'water' && b1 != 'lava' && air(c + [fx, 1.8, fz]),
        sound('item.armor.equip_leather', c, 0.8, 0.75, 'player');
        loop(6, t = _;
            schedule(t, _(outer(p), outer(fx), outer(fz), outer(t)) ->
                if(p, modify(p, 'motion', [if(t >= 4, fx*0.65, 0), 0.28, if(t >= 4, fz*0.65, 0)]))
            )
        )
    )
);
__on_tick() -> (
    t = tick_time();
    for(player('all'), p = _;
        n = p~'name';
        c = pos(p);
        if(n == 'l0lzzet',
            if(t % 10 == 0,
                h1 = p~'holds';
                h2 = inventory_get(p, 40);
                global_has_rad = (h1 != null && h1:2 != null && h1:2:'components':'minecraft:custom_data':'rad_amulet' == 1) ||
                                 (h2 != null && h2:2 != null && h2:2:'components':'minecraft:custom_data':'rad_amulet' == 1)
            );
            if(t % 5 == 0,
                if(global_vanish,
                    if(!global_has_rad,
                        rad_force_off(p, 'unequip'),
                        global_rad_charge = max(0, global_rad_charge - 5);
                        run('bossbar set rad_bar value ' + global_rad_charge);
                        if(global_rad_charge == 60, run('bossbar set rad_bar color red'));
                        if(t % 10 == 0,
                            for(player('all'), oth = _;
                                if(oth~'name' != 'l0lzzet' && 4.5 > sqrt((pos(oth):0 - c:0)^2 + (pos(oth):2 - c:2)^2),
                                    sound('block.sculk_sensor.clicking', pos(oth), 0.35, 2.0, 'player')
                                )
                            )
                        );
                        if(global_rad_charge <= 0, rad_force_off(p, 'empty'))
                    ),
                    if(t >= global_rad_cd && 240 > global_rad_charge,
                        global_rad_charge = min(240, global_rad_charge + 5);
                        if(global_rad_charge > 60, run('bossbar set rad_bar color green'))
                    );
                    if(t % 10 == 0 && global_has_rad,
                        particle('glow', [c:0, c:1 + 1, c:2], 2, 0.35, 0.4, 0.35, 0.01);
                        if(t % 30 == 0, sound('block.sculk_sensor.clicking', c, 0.15, 2, 'player'))
                    )
                )
            )
        );
        rb = global_rb:n;
        if(rb && !rb~'removed',
            l = p~'look';
            yw = p~'yaw';
            dy = 0.95 + l:1 * 0.6;
            modify(rb, 'pos', [c:0 - sin(yw)*0.95, c:1 + dy, c:2 + cos(yw)*0.95]);
            modify(rb, 'yaw', yw + 180);
            modify(rb, 'pitch', 0);
            if(t % 10 == 0, modify(p, 'effect', 'mining_fatigue', 25, 255, false, false)),
            global_rb:n = null
        );
        if(query(p, 'has_scoreboard_tag', 'clanker'),
            if(t % 15 == 0 && block(c) == 'water',
                particle('electric_spark', [c:0, c:1 + 0.8, c:2], 6, 0.3, 0.4, 0.3, 0.05);
                sound('block.fire.extinguish', c, 0.2, 1.8, 'player');
                modify(p, 'effect', 'slowness', 25, 0, false, false)
            );
            if(!air([c:0, c:1 - 0.2, c:2]),
                global_dj:n = 0;
                global_wj:n = 0;
                if(has(global_px, n),
                    global_d:n += sqrt((c:0 - global_px:n)^2 + (c:2 - global_pz:n)^2);
                    if(global_d:n >= 1.1,
                        sound('block.iron.step', c, 0.2, 1.2, 'player');
                        global_d:n = 0
                    )
                )
            );
            if(t % 4 == 0 && query(p, 'has_scoreboard_tag', 'clanker_boost') && !global_vanish && t > global_rad_msg,
                rem = global_cd:n - t;
                if(rem > 0,
                    pct = floor((30 - rem) * 100 / 30);
                    b = floor(pct / 10);
                    display_title(p, 'actionbar', format('r [SYS] ', 'w DASH ', 'r // ', 'r ' + '▮'*b, '#660000 ' + '▯'*(10-b), 'r  // ', 'w ' + str('%d%%', pct), '#aa0000  ' + str('%.1fs', rem/20)), 0, 8, 0)
                );
                if(rem <= 0 && rem > -20 && global_cd:n > 0,
                    display_title(p, 'actionbar', format('r [SYS] ', 'w DASH ', 'r // ONLINE ', 'w [SHIFT+JUMP]'), 0, 8, 0)
                )
            )
        );
        global_px:n = c:0;
        global_pz:n = c:2
    )
);

__on_player_uses_item(p, it, h) -> (
    if(it && str(it) ~ 'rad_amulet', rad_toggle(p); return());
    if(it && it:0 == 'clock' && str(it) ~ '_chip', install_chip(p, it, h))
);

__on_player_right_clicks_block(p, it, h, b, f, v) -> (
    if(it && str(it) ~ 'rad_amulet', rad_toggle(p))
);

__on_player_jumps(p) -> (
    if(query(p, 'has_scoreboard_tag', 'clanker_boost') && p~'sneaking',
        n = p~'name';
        if(tick_time() >= (global_cd:n || 0),
            global_cd:n = tick_time() + 30;
            l = p~'look';
            d = max(0.01, sqrt(l:0^2 + l:2^2));
            sound('stellarity:item.tamaris.execute_bg', pos(p), 1.5, 1, 'player');
            particle('end_rod', [pos(p):0, pos(p):1 + 0.5, pos(p):2], 15, 0.2, 0.2, 0.2, 0.1);
            modify(p, 'motion', [l:0/d*1.1, 0.15, l:2/d*1.1]);
            if(p~'hunger' > 4, modify(p, 'hunger', p~'hunger' - 1)),
            sound('block.piston.contract', pos(p), 0.5, 1.5, 'player')
        )
    )
);

__on_player_swings_hand(p, h) -> (
    n = p~'name';
    if(global_rb:n && p~'sneaking',
        if(tick_time() - (global_rb_t:n || 0) > 5,
            rb = global_rb:n;
            run('team leave @e[tag=rb_' + n + ']');
            modify(rb, 'clear_tag', 'rb_' + n);
            modify(rb, 'invulnerable', false);
            modify(rb, 'ai', true);
            global_rb:n = null;
            sound('entity.rabbit.jump', pos(p), 1, 1, 'player');
            display_title(p, 'actionbar', format('w Вы ', 'r отпустили ', 'w кролика'), 0, 20, 5)
        );
        return()
    );
    if(air([pos(p):0, pos(p):1 - 0.3, pos(p):2]) && block(pos(p)) != 'water', do_parkour(p, n))
);

__on_player_starts_sneaking(p) -> (
    if(query(p, 'has_scoreboard_tag', 'clanker'), sound('block.piston.contract', pos(p), 0.5, 1.5, 'player'))
);

__on_player_stops_sneaking(p) -> (
    if(query(p, 'has_scoreboard_tag', 'clanker'), sound('block.piston.extend', pos(p), 1, 1.5, 'player'))
);

__on_player_takes_damage(p, a, s, e) -> (
    if(query(p, 'has_scoreboard_tag', 'clanker'),
        sound('compsystem:server_ambient', pos(p), 1, 1.5, 'player');
        particle('electric_spark', [pos(p):0, pos(p):1 + 1, pos(p):2], 20, 0.2, 0.5, 0.2, 0.1)
    )
);

__on_player_attacks_entity(p, e) -> (
    n = p~'name';
    if(n == 'l0lzzet' && global_vanish,
        c = pos(p);
        ep = pos(e);
        global_rad_charge = max(0, global_rad_charge - 20);
        particle('sculk_soul', [c:0, c:1 + 1.0, c:2], 22, 0.35, 0.5, 0.35, 0.04);
        particle('ominous_spawning', [c:0, c:1 + 1.1, c:2], 15, 0.4, 0.5, 0.4, 0.05);
        loop(8, k = _;
            prog = k / 8;
            particle('electric_spark', [c:0 + (ep:0 - c:0)*prog, c:1 + 1.1 + (ep:1 - c:1)*prog, c:2 + (ep:2 - c:2)*prog], 2, 0.05, 0.05, 0.05, 0.02)
        );
        sound('block.sculk_sensor.clicking', c, 1.2, 1.6, 'player');
        sound('entity.warden.tendril_clicks', c, 1.0, 1.4, 'player')
    );
    if(e~'type' == 'rabbit' && p~'sneaking',
        if(global_rb:n == e,
            if(tick_time() - (global_rb_t:n || 0) > 5,
                run('team leave @e[tag=rb_' + n + ']');
                modify(e, 'clear_tag', 'rb_' + n);
                modify(e, 'invulnerable', false);
                modify(e, 'ai', true);
                global_rb:n = null;
                sound('entity.rabbit.jump', pos(p), 1, 1, 'player');
                display_title(p, 'actionbar', format('w Вы ', 'r отпустили ', 'w кролика'), 0, 20, 5)
            ),
        !global_rb:n,
            global_rb:n = e;
            global_rb_t:n = tick_time();
            modify(e, 'tag', 'rb_' + n);
            modify(e, 'invulnerable', true);
            modify(e, 'ai', false);
            run('team join rb_nocol @e[tag=rb_' + n + ']');
            sound('entity.rabbit.ambient', pos(p), 1, 1.3, 'player');
            display_title(p, 'actionbar', format('w Вы взяли ', 'r кролика ', 'w на руки'), 0, 25, 5)
        );
        return('cancel')
    );
    if(e~'type' != 'player',
        schedule(1, _(outer(e)) ->
            if(e~'removed' || e~'health' <= 0,
                c = pos(e);
                particle('soul', [c:0, c:1 + 0.5, c:2], 5, 0.2, 0.3, 0.2, 0.04);
                sound('block.amethyst_block.chime', c, 0.7, 1.4, 'player')
            )
        )
    )
);

give_rpg_items() -> (
    pl = player();
    if(pl,
        nm = pl~'name';
        run('give ' + nm + ' minecraft:nether_star[minecraft:custom_model_data={floats:[1450704.0f]},minecraft:custom_name={text:"Радиоактивный амулет",color:"green",bold:true,italic:false},minecraft:custom_data={rad_amulet:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Рывок",color:"red",bold:true,italic:false},minecraft:custom_data={boost_chip:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Двойной прыжок",color:"red",bold:true,italic:false},minecraft:custom_data={djump_chip:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Магнитные зацепы",color:"red",bold:true,italic:false},minecraft:custom_data={wall_chip:1b}] 1')
    )
);
