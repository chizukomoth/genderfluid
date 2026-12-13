__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'give_rpg_items',
        'exo' -> 'give_exo_armor',
        'spec add <target>' -> 'spec_add',
        'spec remove <target>' -> 'spec_remove',
        'spec list' -> 'spec_list'
    },
    'arguments' -> {
        'target' -> {'type' -> 'string'}
    },
    'command_permission' -> 'ops'
};

global_vanish = false;
global_rad_charge = 240;
global_rad_cd = 0;
global_rad_msg = 0;
global_rad_clk = 0;
global_has_rad = false;
global_owner_name = 'l0lzzet';

global_inf_vanish = {};
global_inf_cd = {};
global_inf_clk = {};

global_rb = {};
global_rb_t = {};
global_px = {};
global_pz = {};
global_d = {};
global_cd = {};
global_dj = {};
global_wj = {};
global_swing_cd = {};
global_max_y = {};

global_spec_allow = {};
global_spec_prev_gm = {};
global_spec_clk = {};
global_spec_active = {};

saved_spec = load_app_data();
if(saved_spec != null && has(saved_spec, 'spec_allow'),
    global_spec_allow = saved_spec:'spec_allow'
);

save_spec_data() -> (
    store_app_data({'spec_allow' -> global_spec_allow})
);

run('team add rb_nocol');
run('team modify rb_nocol collisionRule never');
run('bossbar add rad_bar {"text":"☢ СТАБИЛИЗАЦИЯ ИЗОТОПА","color":"green"}');
run('bossbar set rad_bar max 240');
run('bossbar set rad_bar color green');

spec_add(target) -> (
    p = player();
    key = lower(target);
    global_spec_allow:key = true;
    save_spec_data();
    if(p, print(p, format('#72EFDD [☢ Око] ', '#FFFFFF Игрок ' + target + ' добавлен в список допуска.')))
);

spec_remove(target) -> (
    p = player();
    key = lower(target);
    if(has(global_spec_allow, key), delete(global_spec_allow, key));
    save_spec_data();
    pl = player(target);
    if(pl && pl~'gamemode_id' == 3,
        delete(global_spec_active, pl~'name');
        prev = global_spec_prev_gm:(pl~'name') || 'survival';
        run('gamemode ' + prev + ' ' + pl~'name');
        display_title(pl, 'actionbar', format('#FF5555 [Око] Доступ отозван, возврат в тело'), 0, 35, 5)
    );
    if(p, print(p, format('#FFD166 [☢ Око] ', '#FFFFFF Игрок ' + target + ' удалён из списка допуска.')))
);

spec_list() -> (
    p = player();
    if(!p, return());
    names = keys(global_spec_allow);
    if(length(names) == 0,
        print(p, format('#888888 [☢ Око] Список допуска пуст.')),
        print(p, format('#72EFDD [☢ Око] Разрешённые игроки: ', '#FFFFFF ' + join(', ', names)))
    )
);

spec_toggle(p) -> (
    t = tick_time();
    n = p~'name';
    if(t < (global_spec_clk:n || 0), return());
    global_spec_clk:n = t + 10;
    c = pos(p);
    if(!has(global_spec_allow, lower(n)) && 2 > p~'permission_level',
        run('damage ' + n + ' 3');
        modify(p, 'effect', 'poison', 80, 1, false, false);
        modify(p, 'effect', 'nausea', 100, 0, false, false);
        particle('sculk_charge_pop', [c:0, c:1 + 1, c:2], 25, 0.4, 0.5, 0.4, 0.08);
        particle('dust{color:[0.1,1.0,0.2],scale:1.5}', [c:0, c:1 + 1, c:2], 20, 0.5, 0.5, 0.5, 0.05);
        sound('block.sculk_sensor.clicking', c, 1.2, 2.0, 'player');
        sound('block.lava.extinguish', c, 0.8, 1.5, 'player');
        display_title(p, 'actionbar', format('a [☢] ОПАСНО // ', 'w ДОСТУП ЗАПРЕЩЁН'), 0, 35, 5);
        return()
    );
    loop(12, k = _;
        ang = k * 30;
        particle('dust{color:[0.15,1.0,0.25],scale:1.4}', [c:0 + cos(ang)*0.9, c:1 + (k/12)*1.9, c:2 + sin(ang)*0.9], 2, 0.05, 0.05, 0.05, 0.01)
    );
    particle('sculk_soul', [c:0, c:1 + 1, c:2], 22, 0.35, 0.6, 0.35, 0.05);
    particle('spore_blossom_air', [c:0, c:1 + 1, c:2], 25, 0.5, 0.6, 0.5, 0.04);
    sound('block.sculk_sensor.clicking', c, 1.0, 1.9, 'player');
    if(p~'gamemode_id' == 3,
        delete(global_spec_active, n);
        prev = global_spec_prev_gm:n || 'survival';
        run('gamemode ' + prev + ' ' + n);
        sound('block.respawn_anchor.charge', c, 0.9, 1.4, 'player'),
        gm_id = p~'gamemode_id';
        global_spec_prev_gm:n = if(gm_id == 1, 'creative', gm_id == 2, 'adventure', 'survival');
        global_spec_active:n = true;
        run('gamemode spectator ' + n);
        sound('block.conduit.deactivate', c, 1.0, 1.6, 'player')
    )
);

rad_force_off(p, reason) -> (
    if(global_vanish,
        global_vanish = false;
        run('vanish off ' + global_owner_name);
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
    if(p~'name' != global_owner_name,
        run('damage ' + p~'name' + ' 3');
        modify(p, 'effect', 'poison', 80, 1);
        modify(p, 'effect', 'nausea', 120, 0);
        sound('block.sculk_sensor.clicking', pos(p), 1, 2, 'player');
        sound('block.lava.extinguish', pos(p), 0.6, 1.5, 'player');
        particle('sculk_charge_pop', [pos(p):0, pos(p):1 + 1, pos(p):2], 20, 0.4, 0.5, 0.4, 0.08);
        display_title(p, 'actionbar', format('a [☢] ОПАСНО // ', 'w ИЗОТОП ПРИВЯЗАН К ', 'a ' + global_owner_name), 0, 40, 10);
        return()
    );
    if(global_vanish,
        rad_force_off(p, 'manual');
        return()
    );
    rem = global_rad_cd - t;
    if(0 >= rem && global_rad_charge >= 40,
        global_vanish = true;
        run('vanish on ' + global_owner_name);
        c = pos(p);
        particle('sculk_soul', [c:0, c:1 + 1, c:2], 15, 0.4, 0.4, 0.4, 0.04);
        sound('block.conduit.deactivate', c, 1.0, 1.7, 'player');
        schedule(2, _() -> if(global_vanish,
            run('bossbar set rad_bar color ' + (if(global_rad_charge > 60, 'green', 'red')));
            run('bossbar set rad_bar value ' + global_rad_charge);
            run('bossbar set rad_bar players ' + global_owner_name)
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

inf_rad_off(p, reason) -> (
    n = p~'name';
    if(global_inf_vanish:n,
        delete(global_inf_vanish, n);
        run('vanish off ' + n);
        global_inf_cd:n = tick_time() + 60;
        global_rad_msg = tick_time() + 35;
        c = pos(p);
        particle('ominous_spawning', [c:0, c:1 + 1, c:2], 15, 0.4, 0.4, 0.4, 0.03);
        sound('block.respawn_anchor.charge', c, 1.0, 1.5, 'player');
        if(reason == 'unequip',
            display_title(p, 'actionbar', format('#72EFDD [☢] ', 'y СТАБИЛЬНЫЙ ИЗОТОП УБРАН ', 'w // КД 3.0s'), 0, 35, 10),
            display_title(p, 'actionbar', format('#72EFDD [☢] ', 'w СТАБИЛЬНЫЙ ИЗОТОП ОТКЛЮЧЕН ', 'a // ВИДИМЫЙ'), 0, 35, 10)
        )
    )
);

inf_rad_toggle(p) -> (
    t = tick_time();
    n = p~'name';
    if(t < (global_inf_clk:n || 0), return());
    global_inf_clk:n = t + 6;
    rem = (global_inf_cd:n || 0) - t;
    if(rem > 0,
        global_rad_msg = t + 30;
        sound('block.fire.extinguish', pos(p), 0.6, 1.8, 'player');
        display_title(p, 'actionbar', format('#72EFDD [☢] ПЕРЕЗАРЯДКА // ', 'w Осталось: ', 'e ' + str('%.1fs', rem/20)), 0, 30, 5);
        return()
    );
    if(global_inf_vanish:n,
        inf_rad_off(p, 'manual');
        return()
    );
    global_inf_vanish:n = true;
    global_inf_cd:n = t + 60;
    global_rad_msg = t + 35;
    run('vanish on ' + n);
    c = pos(p);
    particle('sculk_soul', [c:0, c:1 + 1, c:2], 15, 0.4, 0.4, 0.4, 0.04);
    sound('block.conduit.deactivate', c, 1.0, 1.7, 'player');
    display_title(p, 'actionbar', format('#72EFDD [☢] ', 'w СТАБИЛЬНЫЙ ИЗОТОП АКТИВЕН ', 'a // НЕВИДИМЫЙ'), 0, 35, 10)
);

install_chip(p, it, h) -> (
    if(!query(p, 'has_scoreboard_tag', 'clanker'),
        run('damage ' + p~'name' + ' 2');
        particle('electric_spark', [pos(p):0, pos(p):1 + 1, pos(p):2], 15, 0.3, 0.4, 0.3, 0.1);
        display_title(p, 'actionbar', format('w Ты че, ', 'r тупой? ', 'w Зачем в себя чип пихать...'), 0, 40, 10);
        return()
    );
    comps = it:2:'components':'minecraft:custom_data';
    if(!comps, return());
    
    m = if(comps:'boost_chip', ['clanker_boost', 'РЫВОК'],
           comps:'djump_chip', ['clanker_djump', 'ДВОЙНОЙ ПРЫЖОК'],
           comps:'speed_chip', ['clanker_speed', 'УСКОРЕНИЕ'],
           comps:'shield_chip', ['clanker_shield', 'ЭНЕРГОЩИТ'],
           comps:'stomp_chip', ['clanker_stomp', 'ТЯЖЕЛАЯ ПОСТУПЬ'],
           ['clanker_wall', 'МАГНИТНЫЕ ЗАЦЕПЫ']);
           
    if(query(p, 'has_scoreboard_tag', m:0),
        display_title(p, 'actionbar', format('r [SYS] ERROR ', 'w // МОДУЛЬ УЖЕ УСТАНОВЛЕН'), 0, 30, 5);
        return()
    );
    run('tag ' + p~'name' + ' add ' + m:0);
    slot = if(h == 'mainhand', p~'selected_slot', 40);
    inventory_set(p, slot, it:1 - 1, it:0, it:2);
    sound('block.beacon.activate', pos(p), 1, 2, 'player');
    display_title(p, 'actionbar', format('r [SYS] ', 'w МОДУЛЬ УСТАНОВЛЕН ', 'r // ', m:1), 0, 40, 10)
);

do_parkour(p, n) -> (
    c = pos(p);
    l = p~'look';
    d = max(0.01, sqrt(l:0^2 + l:2^2));
    if(query(p, 'has_scoreboard_tag', 'clanker'),
        w = first([[0.7,0],[-0.7,0],[0,0.7],[0,-0.7]], !air(c+[_:0,0.5,_:1]) || !air(c+[_:0,1.2,_:1]));
        if(w && query(p, 'has_scoreboard_tag', 'clanker_wall') && 3 > (global_wj:n || 0),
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
            schedule(t, _(p, fx, fz, t) -> 
                if(p, modify(p, 'motion', [if(t >= 4, fx*0.65, 0), 0.28, if(t >= 4, fz*0.65, 0)])),
            p, fx, fz, t)
        )
    )
);

give_exo_armor() -> (
    p = player();
    if(p, run('give ' + p~'name' + ' minecraft:netherite_chestplate[minecraft:custom_name={text:"Экзо-Нагрудник [CLANKER]",color:"dark_red",bold:true,italic:false},minecraft:unbreakable={},minecraft:custom_data={exo_armor:1b},minecraft:attribute_modifiers=[{type:"minecraft:armor",id:"exo_armor",amount:5,operation:"add_value",slot:"chest"}]] 1'));
);

__on_tick() -> (
    t = tick_time();
    for(player('all'), p = _;
        n = p~'name';
        c = pos(p);
        h1 = p~'holds';
        h2 = inventory_get(p, 40);
        
        chest = inventory_get(p, 38);
        is_exo = (chest != null && chest:2 != null && chest:2:'components':'minecraft:custom_data':'exo_armor' == 1);
        has_clanker = query(p, 'has_scoreboard_tag', 'clanker');
        
        if(is_exo && !has_clanker, run('tag ' + n + ' add clanker'));
        if(!is_exo && has_clanker && n != global_owner_name, run('tag ' + n + ' remove clanker'));
        
        if(query(p, 'has_scoreboard_tag', 'clanker_speed'),
            modify(p, 'effect', 'speed', 40, 0, true, false)
        );
        
        if(query(p, 'has_scoreboard_tag', 'clanker_shield') && p~'sneaking' && t % 20 == 0,
            modify(p, 'effect', 'resistance', 40, 2, false, false);
            for(entity_area('monster', c, [4, 4, 4]), m = _;
                modify(m, 'effect', 'slowness', 40, 2, false, false);
                modify(m, 'motion', [(pos(m):0 - c:0), 0.5, (pos(m):2 - c:2)]);
            );
            particle('end_rod', c, 5, 2, 1, 2, 0.1)
        );
        
        has_inf = (h1 != null && h1:2 != null && h1:2:'components':'minecraft:custom_data':'rad_amulet_inf' == 1) ||
                  (h2 != null && h2:2 != null && h2:2:'components':'minecraft:custom_data':'rad_amulet_inf' == 1);
                  
        if(p~'gamemode_id' != 3 && global_spec_active:n,
            delete(global_spec_active, n)
        );
        if(p~'gamemode_id' == 3 && global_spec_active:n,
            if(t % 6 == 0,
                particle('dust{color:[0.15,1.0,0.25],scale:1.1}', [c:0, c:1 + 0.8, c:2], 2, 0.25, 0.25, 0.25, 0.01);
                particle('spore_blossom_air', [c:0, c:1 + 0.9, c:2], 2, 0.3, 0.3, 0.3, 0.01)
            );
            if(t % 25 == 0,
                sound('block.sculk_sensor.clicking', c, 0.2, 2.0, 'player')
            )
        );
        if(t % 5 == 0 && global_inf_vanish:n && !has_inf,
            inf_rad_off(p, 'unequip')
        );
        if(n == global_owner_name,
            if(t % 10 == 0,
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
                                if(oth~'name' != global_owner_name && 4.5 > sqrt((pos(oth):0 - c:0)^2 + (pos(oth):2 - c:2)^2),
                                    sound('block.sculk_sensor.clicking', pos(oth), 0.35, 2.0, 'player')
                                )
                            )
                        );
                        if(0 >= global_rad_charge, rad_force_off(p, 'empty'))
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
                    global_d:n = (global_d:n || 0) + sqrt((c:0 - global_px:n)^2 + (c:2 - global_pz:n)^2);
                    if(global_d:n >= 1.1,
                        sound('block.iron.step', c, 0.2, 1.2, 'player');
                        global_d:n = 0
                    )
                );
                
                if(has(global_max_y, n),
                    fall_h = global_max_y:n - c:1;
                    if(query(p, 'has_scoreboard_tag', 'clanker_stomp') && fall_h >= 3 && block([c:0, c:1 - 0.2, c:2]) != 'water' && block([c:0, c:1 - 0.2, c:2]) != 'lava',
                        sound('entity.generic.explode', c, 1.0, 0.5, 'player');
                        particle('explosion_emitter', c, 2, 2, 1, 2, 0);
                        for(entity_area('monster', c, [5, 3, 5]), m = _;
                            run('damage @e[uuid=' + m~'uuid' + ',limit=1] 6 minecraft:explosion');
                        );
                    );
                );
                global_max_y:n = c:1;
            ,
                global_max_y:n = max(global_max_y:n || c:1, c:1);
            );
            
            if(t % 4 == 0 && query(p, 'has_scoreboard_tag', 'clanker_boost') && !global_vanish && !global_inf_vanish:n && t > global_rad_msg,
                rem = (global_cd:n || 0) - t;
                if(rem > 0,
                    pct = floor((30 - rem) * 100 / 30);
                    b = floor(pct / 10);
                    display_title(p, 'actionbar', format('r [SYS] ', 'w DASH ', 'r // ', 'r ' + '▮'*b, '#660000 ' + '▯'*(10-b), 'r  // ', 'w ' + str('%d%%', pct), '#aa0000  ' + str('%.1fs', rem/20)), 0, 8, 0)
                );
                if(0 >= rem && rem > -20 && (global_cd:n || 0) > 0,
                    display_title(p, 'actionbar', format('r [SYS] ', 'w DASH ', 'r // ONLINE ', 'w [SHIFT+JUMP]'), 0, 8, 0)
                )
            )
        );
        global_px:n = c:0;
        global_pz:n = c:2
    )
);

__on_player_uses_item(p, it, h) -> (
    if(it && it:2 != null,
        comps = it:2:'components':'minecraft:custom_data';
        if(comps,
            if(comps:'spec_eye' == 1, spec_toggle(p); return('cancel'));
            if(comps:'rad_amulet_inf' == 1, inf_rad_toggle(p); return());
            if(comps:'rad_amulet' == 1, rad_toggle(p); return());
            if(it:0 == 'clock' && (comps:'boost_chip' || comps:'djump_chip' || comps:'wall_chip' || comps:'speed_chip' || comps:'shield_chip' || comps:'stomp_chip'), install_chip(p, it, h))
        )
    )
);

__on_player_right_clicks_block(p, it, h, b, f, v) -> (
    if(it && it:2 != null,
        comps = it:2:'components':'minecraft:custom_data';
        if(comps,
            if(comps:'spec_eye' == 1, spec_toggle(p); return('cancel'));
            if(comps:'rad_amulet_inf' == 1, inf_rad_toggle(p); return());
            if(comps:'rad_amulet' == 1, rad_toggle(p))
        )
    )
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
    t = tick_time();
    if(global_rb:n && p~'sneaking',
        if(t - (global_rb_t:n || 0) > 5,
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
    if(t > (global_swing_cd:n || 0) && air([pos(p):0, pos(p):1 - 0.3, pos(p):2]) && block(pos(p)) != 'water',
        global_swing_cd:n = t + 10;
        do_parkour(p, n)
    )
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
    if((n == global_owner_name && global_vanish) || global_inf_vanish:n,
        c = pos(p);
        ep = pos(e);
        if(n == global_owner_name && global_vanish, global_rad_charge = max(0, global_rad_charge - 20));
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
        schedule(1, _(e) ->
            if(e~'removed' || 0 >= e~'health',
                c = pos(e);
                particle('soul', [c:0, c:1 + 0.5, c:2], 5, 0.2, 0.3, 0.2, 0.04);
                sound('block.amethyst_block.chime', c, 0.7, 1.4, 'player')
            ),
        e)
    )
);

give_rpg_items() -> (
    pl = player();
    if(pl,
        nm = pl~'name';
        run('give ' + nm + ' minecraft:ender_eye[minecraft:custom_name={text:"Око Спектатора",color:"green",bold:true,italic:false},minecraft:enchantment_glint_override=true,minecraft:custom_data={spec_eye:1b}] 1');
        run('give ' + nm + ' minecraft:nether_star[minecraft:custom_model_data={floats:[1450704.0]},minecraft:custom_name={text:"Радиоактивный амулет",color:"green",bold:true,italic:false},minecraft:custom_data={rad_amulet:1b}] 1');
        run('give ' + nm + ' minecraft:nether_star[minecraft:custom_model_data={floats:[1450704.0]},minecraft:custom_name={text:"Стабильный изотоп",color:"aqua",bold:true,italic:false},minecraft:custom_data={rad_amulet_inf:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Рывок",color:"red",bold:true,italic:false},minecraft:custom_data={boost_chip:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Двойной прыжок",color:"red",bold:true,italic:false},minecraft:custom_data={djump_chip:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Магнитные зацепы",color:"red",bold:true,italic:false},minecraft:custom_data={wall_chip:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Ускорение",color:"blue",bold:true,italic:false},minecraft:custom_data={speed_chip:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Энергощит",color:"gold",bold:true,italic:false},minecraft:custom_data={shield_chip:1b}] 1');
        run('give ' + nm + ' minecraft:clock[minecraft:custom_name={text:"Модуль: Тяжелая поступь",color:"dark_gray",bold:true,italic:false},minecraft:custom_data={stomp_chip:1b}] 1')
    )
);
