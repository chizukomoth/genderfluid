__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'command_permission' -> 2,
    'commands' -> {
        'airstrike <x> <z>' -> 'cmd_airstrike',
        'airstrike_here <rad> <count> <delay> <pwr>' -> 'cmd_airstrike_here',
        'launcher' -> 'cmd_launcher',
        'targeter' -> 'cmd_targeter',
        'nuke_wand' -> 'cmd_nuke_wand',
        'cluster_wand' -> 'cmd_cluster_wand',
        'napalm_here' -> 'cmd_napalm_here'
    },
    'arguments' -> {
        'x' -> {'type' -> 'float'},
        'z' -> {'type' -> 'float'},
        'rad' -> {'type' -> 'float', 'min' -> 4.0, 'max' -> 100.0},
        'count' -> {'type' -> 'int', 'min' -> 1, 'max' -> 200},
        'delay' -> {'type' -> 'int', 'min' -> 1, 'max' -> 100},
        'pwr' -> {'type' -> 'float', 'min' -> 1.0, 'max' -> 20.0}
    }
};

global_cd = {};
global_bar_id = 0;

global_as_boom(rx, ry, rz, pwr) -> (
    p = max(1, pwr || 4);
    sound('entity.generic.explode', [rx, ry, rz], 3.5, 0.5, 'player');
    sound('entity.dragon_fireball.explode', [rx, ry, rz], 3.0, 0.6, 'player');
    particle('explosion_emitter', [rx, ry+1, rz], floor(p), 1.5, 1.0, 1.5, 0);
    particle('campfire_signal_smoke', [rx, ry+1, rz], 30, 2.5, 1.5, 2.5, 0.03);
    particle('lava', [rx, ry+1, rz], 25, 2.0, 1.0, 2.0, 0.12);
    
    run('shake at ' + floor(rx) + ' ' + floor(ry) + ' ' + floor(rz) + ' ' + (p*12) + ' 0.45 18 2');
    
    for(entity_area('living', [rx, ry, rz], [p*2, p*2, p*2]), ent = _;
        run('damage @e[uuid=' + ent~'uuid' + ',limit=1] ' + (p*5.5) + ' minecraft:explosion');
        dist = sqrt((pos(ent):0 - rx)^2 + (pos(ent):2 - rz)^2);
        if(dist < p*2.2, (
            d = max(0.1, dist);
            modify(ent, 'motion', [(pos(ent):0 - rx)/d * 1.5, 0.85, (pos(ent):2 - rz)/d * 1.5]);
        ));
    );
    
    for(range(-p, p+1), ox = _;
        for(range(-p, p+1), oy = _;
            for(range(-p, p+1), oz = _;
                d3 = sqrt(ox^2 + oy^2 + oz^2);
                if(p >= d3, (
                    bp = [floor(rx + ox), floor(ry + oy), floor(rz + oz)];
                    bname = block(bp);
                    if(!air(bp) && bname != 'bedrock' && bname != 'end_portal_frame' && bname != 'command_block' && bname != 'repeating_command_block' && bname != 'chain_command_block' && bname != 'obsidian', (
                        if(d3 > (p - 1.1) && rand(3) == 0,
                            set(bp, 'magma_block');
                        ,
                            set(bp, 'air');
                        );
                    ));
                ));
            );
        );
    );
);

global_as_curve_rocket(sx, sy, sz, tx, ty, tz, arc, steps, pwr) -> (
    st = max(5, steps || 22);
    mx = (sx + tx) / 2 + (rand(36) - 18);
    my = max(sy, ty) + max(5, arc || 25);
    mz = (sz + tz) / 2 + (rand(36) - 18);
    
    sound('entity.phantom.swoop', [tx, ty+15, tz], 2.5, 0.5, 'player');
    sound('entity.firework_rocket.launch', [sx, sy, sz], 2.5, 0.7, 'player');
    
    loop(st + 1, i = _;
        schedule(i, _(sx, sy, sz, mx, my, mz, tx, ty, tz, st, i, pwr) -> (
            t = i / st;
            u = 1 - t;
            nx = u*u*sx + 2*u*t*mx + t*t*tx;
            ny = u*u*sy + 2*u*t*my + t*t*ty;
            nz = u*u*sz + 2*u*t*mz + t*t*tz;
            
            particle('flame', [nx, ny, nz], 8, 0.15, 0.15, 0.15, 0.02);
            particle('lava', [nx, ny, nz], 3, 0.1, 0.1, 0.1, 0.04);
            particle('campfire_signal_smoke', [nx, ny, nz], 5, 0.2, 0.2, 0.2, 0.01);
            particle('end_rod', [nx, ny, nz], 2, 0.05, 0.05, 0.05, 0);
            
            if(i == st, global_as_boom(tx, ty, tz, pwr));
        ), sx, sy, sz, mx, my, mz, tx, ty, tz, st, i, pwr);
    );
);

global_airstrike(x, z, rad, count, delay, pwr) -> (
    cx = floor(x);
    cz = floor(z);
    cy = top('terrain', cx, 0, cz);
    r = max(4, rad || 16);
    cnt = max(1, count || 14);
    del = max(1, delay || 6);
    pw = max(1, pwr || 4);
    
    global_bar_id = (global_bar_id + 1) % 1000;
    bar = 'as_warn_' + global_bar_id;
    
    run('bossbar add ' + bar + ' {"text":"УГРОЗА АВИАУДАРА","color":"red"}');
    run('bossbar set ' + bar + ' max 100');
    run('bossbar set ' + bar + ' players @a');
    
    run('execute as @a at @s run playsound aeterna:aeterna.agru_warning master @s ~ ~ ~ 1 1');
    run('execute as @a at @s run playsound compsystem:warn-sky master @s ~ ~ ~ 1 1');
    
    for(range(16), w = _;
        schedule(w * 5, _(cx, cy, cz, r, w, bar) -> (
            run('bossbar set ' + bar + ' value ' + floor(100 - (w / 15) * 100));
            for(range(0, 360, 15), ang = _;
                px = cx + cos(ang) * r;
                pz = cz + sin(ang) * r;
                py = top('terrain', floor(px), 0, floor(pz)) + 0.3;
                particle('flame', [px, py, pz], 1, 0, 0, 0, 0);
            );
            for(range(0, 35, 2), h = _;
                particle('end_rod', [cx+0.5, cy+h, cz+0.5], 1, 0, 0, 0, 0);
            );
            if(w % 3 == 0, run('shake at ' + cx + ' ' + cy + ' ' + cz + ' 50 0.45 12 1'));
            if(w == 15, run('bossbar remove ' + bar));
        ), cx, cy, cz, r, w, bar);
    );
    
    loop(cnt, i = _;
        schedule(80 + i * del + floor(rand(3)), _(cx, cz, r, pw) -> (
            ang = rand(360);
            dist = sqrt(rand(1000)/1000) * r;
            tx = cx + cos(ang) * dist;
            tz = cz + sin(ang) * dist;
            ty = top('terrain', floor(tx), 0, floor(tz));
            
            sx = tx + (rand(50) - 25);
            sz = tz + (rand(50) - 25);
            sy = ty + 75;
            
            global_as_curve_rocket(sx, sy, sz, tx, ty, tz, 15, 22, pw);
        ), cx, cz, r, pw);
    );
);

global_rad_zone(cx, cy, cz, r, duration) -> (
    if(duration <= 0, return());
    for(entity_area('living', [cx, cy, cz], [r, r, r]), ent = _;
        if(ent~'type' == 'player', (
            modify(ent, 'effect', 'wither', 60, 1, false, false);
            modify(ent, 'effect', 'hunger', 60, 2, false, false);
            modify(ent, 'effect', 'nausea', 100, 0, false, false);
        ), (
            run('damage @e[uuid=' + ent~'uuid' + ',limit=1] 2 minecraft:magic');
        ));
    );
    particle('dust{"color":[0.1,1.0,0.1],"scale":3.0}', [cx, cy+2, cz], 50, r, 2, r, 0);
    schedule(20, _(cx, cy, cz, r, duration) -> global_rad_zone(cx, cy, cz, r, duration - 1), cx, cy, cz, r, duration);
);

global_nuke_boom(rx, ry, rz) -> (
    sound('entity.generic.explode', [rx, ry, rz], 10.0, 0.1, 'player');
    sound('entity.dragon_fireball.explode', [rx, ry, rz], 10.0, 0.1, 'player');
    sound('entity.lightning_bolt.thunder', [rx, ry, rz], 10.0, 0.5, 'player');
    run('shake at ' + floor(rx) + ' ' + floor(ry) + ' ' + floor(rz) + ' 300 2.0 200 5');
    
    spawn('firework_rocket', [rx, ry+1.5, rz], '{LifeTime:0,FireworksItem:{id:"minecraft:firework_rocket",count:1,components:{"minecraft:fireworks":{flight_duration:1,explosions:[{shape:"large_ball",colors:[I;16777215],fade_colors:[I;16777215],has_trail:true,has_twinkle:true}]}}}}');
    
    for(range(0, 50, 2), h = _;
        schedule(h / 2, _(rx, ry, rz, h) -> (
            particle('cloud', [rx, ry + h, rz], 20, h*0.5, 1, h*0.5, 0.1);
            particle('explosion_emitter', [rx, ry + h, rz], floor(h/5), h*0.5, 1, h*0.5, 0);
            if(h % 10 == 0, particle('campfire_signal_smoke', [rx, ry + h, rz], 100, h*0.8, 2, h*0.8, 0.05));
        ), rx, ry, rz, h);
    );
    
    for(range(0, 360, 10), ang = _;
        schedule(10, _(rx, ry, rz, ang) -> (
            for(range(1, 30), dist = _;
                px = rx + cos(ang) * dist;
                pz = rz + sin(ang) * dist;
                py = top('terrain', floor(px), 0, floor(pz));
                if(air([px, py, pz]), (
                    particle('flame', [px, py, pz], 1, 0, 0, 0, 0);
                    if(rand(5) == 0, set([floor(px), py, floor(pz)], 'fire'));
                ));
            );
        ), rx, ry, rz, ang);
    );
    
    for(range(-30, 31), ox = _;
        for(range(-30, 31), oy = _;
            for(range(-30, 31), oz = _;
                d3 = sqrt(ox^2 + oy^2 + oz^2);
                if(30 >= d3, (
                    bp = [floor(rx + ox), floor(ry + oy), floor(rz + oz)];
                    bname = block(bp);
                    if(!air(bp) && bname != 'bedrock' && bname != 'end_portal_frame' && bname != 'obsidian' && bname != 'command_block' && bname != 'repeating_command_block' && bname != 'chain_command_block', (
                        if(d3 > 27.0 && rand(4) == 0,
                            set(bp, 'magma_block');
                        ,
                            set(bp, 'air');
                        );
                    ));
                ));
            );
        );
    );
    
    for(entity_area('living', [rx, ry, rz], [35, 35, 35]), ent = _;
        dist = sqrt((pos(ent):0 - rx)^2 + (pos(ent):2 - rz)^2);
        if(dist < 35, (
            run('damage @e[uuid=' + ent~'uuid' + ',limit=1] ' + max(10, 100 - dist*2) + ' minecraft:explosion');
            d = max(0.1, dist);
            modify(ent, 'motion', [(pos(ent):0 - rx)/d * 4, 2.5, (pos(ent):2 - rz)/d * 4]);
        ));
    );
    
    global_rad_zone(rx, ry, rz, 30, 15);
);

global_homing_tick(x, y, z, target, pwr, life) -> (
    if(life <= 0, (
        global_as_boom(x, y, z, pwr);
        return();
    ));
    if(!target || !query(target, 'health'), (
        global_as_boom(x, y, z, pwr);
        return();
    ));
    
    t_pos = pos(target) + [0, 1, 0];
    dx = t_pos:0 - x;
    dy = t_pos:1 - y;
    dz = t_pos:2 - z;
    dist = sqrt(dx^2 + dy^2 + dz^2);
    
    if(dist < 2.0,
        global_as_boom(x, y, z, pwr);
    , (
        nx = x + (dx/dist) * 3.5;
        ny = y + (dy/dist) * 3.5;
        nz = z + (dz/dist) * 3.5;
        
        particle('flame', [x, y, z], 10, 0.1, 0.1, 0.1, 0.02);
        particle('end_rod', [x, y, z], 3, 0, 0, 0, 0);
        particle('campfire_signal_smoke', [x, y, z], 2, 0.1, 0.1, 0.1, 0.01);
        sound('entity.firework_rocket.fly', [x, y, z], 1.0, 1.0, 'player');
        
        schedule(1, _(nx, ny, nz, target, pwr, life) -> global_homing_tick(nx, ny, nz, target, pwr, life - 1), nx, ny, nz, target, pwr, life - 1);
    ));
);

global_homing_rocket(sx, sy, sz, target, pwr) -> (
    sound('entity.firework_rocket.launch', [sx, sy, sz], 2.0, 0.6, 'player');
    schedule(1, _(sx, sy, sz, target, pwr) -> global_homing_tick(sx, sy, sz, target, pwr, 150), sx, sy, sz, target, pwr);
);

global_cluster_rocket(sx, sy, sz, tx, ty, tz) -> (
    st = 30;
    mx = (sx + tx) / 2 + (rand(20) - 10);
    my = max(sy, ty) + 50;
    mz = (sz + tz) / 2 + (rand(20) - 10);
    sound('entity.firework_rocket.launch', [sx, sy, sz], 3.0, 0.5, 'player');
    
    loop(st + 1, i = _;
        schedule(i, _(sx, sy, sz, mx, my, mz, tx, ty, tz, st, i) -> (
            t = i / st;
            u = 1 - t;
            nx = u*u*sx + 2*u*t*mx + t*t*tx;
            ny = u*u*sy + 2*u*t*my + t*t*ty;
            nz = u*u*sz + 2*u*t*mz + t*t*tz;
            
            particle('flame', [nx, ny, nz], 5, 0.2, 0.2, 0.2, 0.02);
            particle('campfire_signal_smoke', [nx, ny, nz], 5, 0.2, 0.2, 0.2, 0.01);
            
            if(i == st, (
                sound('entity.generic.explode', [nx, ny, nz], 3.0, 1.5, 'player');
                for(range(15), b = _;
                    schedule(b * 2, _(nx, ny, nz) -> (
                        bx = nx + (rand(16) - 8);
                        bz = nz + (rand(16) - 8);
                        by = top('terrain', floor(bx), 0, floor(bz));
                        global_as_boom(bx, by, bz, 3);
                    ), nx, ny, nz);
                );
            ));
        ), sx, sy, sz, mx, my, mz, tx, ty, tz, st, i);
    );
);

global_napalm_strike(cx, cy, cz, r) -> (
    sound('entity.generic.explode', [cx, cy, cz], 3.0, 0.8, 'player');
    particle('explosion_emitter', [cx, cy, cz], 10, r, 2, r, 0);
    
    for(range(100), f = _;
        fx = floor(cx + (rand(r*20)/10) - r);
        fz = floor(cz + (rand(r*20)/10) - r);
        fy = top('terrain', fx, 0, fz);
        if(air([fx, fy, fz]) && !air([fx, fy-1, fz]), (
            set([fx, fy, fz], 'fire');
        ));
    );
    
    for(entity_area('living', [cx, cy, cz], [r, r, r]), ent = _;
        if(ent~'type' == 'player', (
            modify(ent, 'effect', 'slowness', 200, 1, false, false);
        ));
        run('damage @e[uuid=' + ent~'uuid' + ',limit=1] 10 minecraft:on_fire');
    );
    
    for(range(10), i = _;
        schedule(i * 20, _(cx, cy, cz, r) -> (
            for(range(20), p = _;
                px = cx + rand(r*20)/10 - r;
                pz = cz + rand(r*20)/10 - r;
                py = top('terrain', floor(px), 0, floor(pz));
                particle('flame', [px, py, pz], 5, 1, 1, 1, 0.05);
                if(rand(3) == 0 && air([px, py, pz]), set([floor(px), py, floor(pz)], 'fire'));
            );
        ), cx, cy, cz, r);
    );
);

cmd_airstrike(x, z) -> (
    global_airstrike(x, z, 16, 14, 6, 4);
);

cmd_airstrike_here(rad, count, delay, pwr) -> (
    p = player();
    if(p, global_airstrike(pos(p):0, pos(p):2, rad, count, delay, pwr));
);

cmd_napalm_here() -> (
    p = player();
    if(p, (
        global_napalm_strike(pos(p):0, pos(p):1, pos(p):2, 15);
    ));
);

cmd_launcher() -> (
    p = player();
    if(p, run('give ' + p~'name' + ' minecraft:crossbow[minecraft:custom_name={text:"Ракетница Самонавод",color:"gold",bold:true,italic:false},minecraft:enchantment_glint_override=true,minecraft:charged_projectiles=[{id:"minecraft:firework_rocket",count:1}],minecraft:custom_data={as_launcher:1b}] 1'));
);

cmd_targeter() -> (
    p = player();
    if(p, run('give ' + p~'name' + ' minecraft:spyglass[minecraft:custom_name={text:"Целеуказатель (Авиаудар)",color:"red",bold:true,italic:false},minecraft:enchantment_glint_override=true,minecraft:custom_data={as_targeter:1b}] 1'));
);

cmd_nuke_wand() -> (
    p = player();
    if(p, run('give ' + p~'name' + ' minecraft:totem_of_undying[minecraft:custom_name={text:"Ядерный Чемодан",color:"dark_red",bold:true,italic:false},minecraft:enchantment_glint_override=true,minecraft:custom_data={as_nuke:1b}] 1'));
);

cmd_cluster_wand() -> (
    p = player();
    if(p, run('give ' + p~'name' + ' minecraft:fire_charge[minecraft:custom_name={text:"Кассетный Маяк",color:"red",bold:true,italic:false},minecraft:enchantment_glint_override=true,minecraft:custom_data={as_cluster:1b}] 1'));
);

cmd_nuke_here() -> (
    p = player();
    if(p, (
        px = pos(p):0; py = pos(p):1; pz = pos(p):2;
        global_bar_id = (global_bar_id + 1) % 1000;
        bar = 'nuke_warn_' + global_bar_id;
        run('bossbar add ' + bar + ' {"text":"ВНИМАНИЕ: ЯДЕРНЫЙ УДАР","color":"red"}');
        run('bossbar set ' + bar + ' max 100');
        run('bossbar set ' + bar + ' players @a');
        for(range(10), w = _;
            schedule(w * 10, _(bar, w, px, py, pz) -> (
                run('bossbar set ' + bar + ' value ' + (100 - w*10));
                sound('block.note_block.pling', [px, py, pz], 5.0, 0.5, 'player');
                if(w == 9, (
                    run('bossbar remove ' + bar);
                    global_nuke_boom(px, py, pz);
                ));
            ), bar, w, px, py, pz);
        );
    ));
);

cmd_cluster_here() -> (
    p = player();
    if(p, (
        px = pos(p):0; py = pos(p):1; pz = pos(p):2;
        for(range(5), i = _;
            schedule(i * 10, _(px, py, pz) -> (
                global_cluster_rocket(px + rand(20) - 10, py + 100, pz + rand(20) - 10, px, py, pz);
            ), px, py, pz);
        );
    ));
);

__on_player_uses_item(player, item, hand) -> (
    if(hand != 'mainhand', return());
    
    nbt = item:2;
    if(!nbt, return());
    comps = nbt:'components';
    if(!comps, return());
    custom_data = comps:'minecraft:custom_data';
    if(!custom_data, return());
    
    if(custom_data:'as_targeter', (
        if(player~'permission_level' < 2, ( display_title(player, 'actionbar', format('c [СИСТЕМА] ', 'w НЕТ ПРАВ ОПЕРАТОРА'), 0, 20, 5); return('cancel'); ));
        if(tick_time() < (global_cd:(player~'name') || 0), ( display_title(player, 'actionbar', format('r [ПЕРЕЗАРЯДКА] ','c Подождите...'), 0, 20, 5); return('cancel'); ));
        
        tr = query(player, 'trace', 140, 'blocks');
        if(tr, (
            bp = pos(tr);
            global_airstrike(bp:0, bp:2, 16, 14, 6, 4);
            display_title(player, 'actionbar', format('r [АОС] КООРДИНАТЫ ПЕРЕДАНЫ // ','e '+floor(bp:0)+', '+floor(bp:2)), 0, 40, 10);
            sound('ui.button.click', pos(player), 1, 1.5, 'player');
            global_cd:(player~'name') = tick_time() + 100;
        ), (
            display_title(player, 'actionbar', format('c [АОС] ЦЕЛЬ ВНЕ ЗОНЫ ДОСЯГАЕМОСТИ'), 0, 30, 5);
        ));
        return('cancel');
    ));
    
    if(custom_data:'as_launcher', (
        if(player~'permission_level' < 2, ( display_title(player, 'actionbar', format('c [СИСТЕМА] ', 'w НЕТ ПРАВ ОПЕРАТОРА'), 0, 20, 5); return('cancel'); ));
        if(tick_time() < (global_cd:(player~'name') || 0), ( display_title(player, 'actionbar', format('r [ПЕРЕЗАРЯДКА] ','c Подождите...'), 0, 20, 5); return('cancel'); ));
        
        tr = query(player, 'trace', 150, 'entities');
        sp = pos(player);
        sx = sp:0; sy = sp:1 + 1.5; sz = sp:2;
        
        target = if(tr, tr, null);
        if(!target, (
            dist_ent = entity_area('living', pos(player), [100.0, 100.0, 100.0]);
            if(dist_ent, (
                nearest = null;
                min_d = 999999;
                p_pos = pos(player);
                for(dist_ent, e = _;
                    if(e != player, (
                        e_pos = pos(e);
                        d = sqrt((e_pos:0-p_pos:0)^2 + (e_pos:1-p_pos:1)^2 + (e_pos:2-p_pos:2)^2);
                        if(d < min_d, (
                            min_d = d;
                            nearest = e;
                        ));
                    ));
                );
                if(nearest, target = nearest);
            ));
        ));
        
        if(target, (
            run('shake ' + player~'name' + ' 0.6 8 2');
            global_homing_rocket(sx, sy, sz, target, 4);
            display_title(player, 'actionbar', format('g [РАКЕТНИЦА] ЦЕЛЬ ЗАХВАЧЕНА!'), 0, 20, 5);
        ), (
            display_title(player, 'actionbar', format('c [РАКЕТНИЦА] ЦЕЛЬ НЕ НАЙДЕНА!'), 0, 20, 5);
        ));
        
        global_cd:(player~'name') = tick_time() + 40;
        return('cancel');
    ));
    
    if(custom_data:'as_nuke', (
        if(player~'permission_level' < 2, ( display_title(player, 'actionbar', format('c [СИСТЕМА] ', 'w НЕТ ПРАВ ОПЕРАТОРА'), 0, 20, 5); return('cancel'); ));
        if(tick_time() < (global_cd:(player~'name') || 0), ( display_title(player, 'actionbar', format('r [ПЕРЕЗАРЯДКА] ','c Подождите...'), 0, 20, 5); return('cancel'); ));
        
        cmd_nuke_here();
        global_cd:(player~'name') = tick_time() + 600;
        return('cancel');
    ));
    
    if(custom_data:'as_cluster', (
        if(player~'permission_level' < 2, ( display_title(player, 'actionbar', format('c [СИСТЕМА] ', 'w НЕТ ПРАВ ОПЕРАТОРА'), 0, 20, 5); return('cancel'); ));
        if(tick_time() < (global_cd:(player~'name') || 0), ( display_title(player, 'actionbar', format('r [ПЕРЕЗАРЯДКА] ','c Подождите...'), 0, 20, 5); return('cancel'); ));
        
        cmd_cluster_here();
        global_cd:(player~'name') = tick_time() + 200;
        return('cancel');
    ));
);
