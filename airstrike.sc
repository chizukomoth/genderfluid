__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'airstrike <x> <z>' -> 'cmd_airstrike',
        'airstrike_here <rad> <count> <delay> <pwr>' -> 'cmd_airstrike_here',
        'launcher' -> 'cmd_launcher',
        'targeter' -> 'cmd_targeter'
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

global_as_boom(rx, ry, rz, pwr) -> (
    p = max(1, pwr || 4);
    sound('entity.generic.explode', [rx, ry, rz], 3.5, 0.5, 'player');
    sound('entity.dragon_fireball.explode', [rx, ry, rz], 3.0, 0.6, 'player');
    particle('explosion_emitter', [rx, ry+1, rz], floor(p), 1.5, 1.0, 1.5, 0);
    particle('campfire_signal_smoke', [rx, ry+1, rz], 30, 2.5, 1.5, 2.5, 0.03);
    particle('lava', [rx, ry+1, rz], 25, 2.0, 1.0, 2.0, 0.12);
    
    spawn('firework_rocket', [rx, ry+1.5, rz], '{LifeTime:0,FireworksItem:{id:"minecraft:firework_rocket",count:1,components:{"minecraft:fireworks":{flight_duration:1,explosions:[{shape:"large_ball",colors:[I;16711680,16753920,16776960],fade_colors:[I;16711680],has_trail:true,has_twinkle:true}]}}}}');
    
    run('shake at ' + floor(rx) + ' ' + floor(ry) + ' ' + floor(rz) + ' ' + (p*12) + ' ' + (round(p*0.45*100)/100) + ' 18 2');
    
    for(player('all'), pl = _;
        dist = sqrt((pos(pl):0 - rx)^2 + (pos(pl):2 - rz)^2);
        if((p*2.2) > dist,
            dx = pos(pl):0 - rx;
            dz = pos(pl):2 - rz;
            d = max(0.1, sqrt(dx^2 + dz^2));
            modify(pl, 'motion', [dx/d*1.5, 0.85, dz/d*1.5]);
        );
    );
    
    for(entity_area('living', [rx, ry, rz], [p*2, p*2, p*2]), ent = _;
        run('damage @e[uuid=' + ent~'uuid' + ',limit=1] ' + (p*5.5) + ' minecraft:explosion');
    );
    
    for(range(-p, p+1), ox = _;
        for(range(-p, p+1), oy = _;
            for(range(-p, p+1), oz = _;
                d3 = sqrt(ox^2 + oy^2 + oz^2);
                if(p >= d3,
                    bp = [floor(rx + ox), floor(ry + oy), floor(rz + oz)];
                    bname = block(bp);
                    if(!air(bp) && bname != 'bedrock' && bname != 'end_portal_frame' && bname != 'command_block' && bname != 'repeating_command_block' && bname != 'chain_command_block',
                        if(d3 > (p - 1.1) && rand(3) == 0,
                            set(bp, 'magma_block');
                        ,
                            set(bp, 'air');
                        );
                    );
                );
            );
        );
    );
    
    for(range(p*2.5), fx = floor(rx + rand(p*2) - p);
        fz = floor(rz + rand(p*2) - p);
        fy = top('terrain', fx, 0, fz);
        if(air([fx, fy, fz]) && !air([fx, fy-1, fz]),
            set([fx, fy, fz], 'fire');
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
        schedule(i, _(outer(sx), outer(sy), outer(sz), outer(mx), outer(my), outer(mz), outer(tx), outer(ty), outer(tz), outer(st), outer(i), outer(pwr)) -> (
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
        ));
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
    
    run('execute as @a at @s run playsound aeterna:aeterna.agru_warning master @s ~ ~ ~ 1 1');
    run('execute as @a at @s run playsound compsystem:warn-sky master @s ~ ~ ~ 1 1');
    run('tellraw @a ["",{"text":"[АОС] ","color":"red","bold":true},{"text":"Внимание! Ожидается авиаудар по координатам: ","color":"white"},{"text":"X: ' + cx + ', Z: ' + cz + '","color":"yellow","bold":true},{"text":". Срочно покиньте зону прилёта!","color":"white"}]');
    
    loop(16, w = _;
        schedule(w * 5, _(outer(cx), outer(cy), outer(cz), outer(r), outer(w)) -> (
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
        ));
    );
    
    loop(cnt, i = _;
        schedule(80 + i * del + floor(rand(3)), _(outer(cx), outer(cz), outer(r), outer(pw)) -> (
            ang = rand(360);
            dist = sqrt(rand(1000)/1000) * r;
            tx = cx + cos(ang) * dist;
            tz = cz + sin(ang) * dist;
            ty = top('terrain', floor(tx), 0, floor(tz));
            
            sx = tx + (rand(50) - 25);
            sz = tz + (rand(50) - 25);
            sy = ty + 75;
            
            global_as_curve_rocket(sx, sy, sz, tx, ty, tz, 15, 22, pw);
        ));
    );
);

cmd_airstrike(x, z) -> (
    global_airstrike(x, z, 16, 14, 6, 4);
);

cmd_airstrike_here(rad, count, delay, pwr) -> (
    p = player();
    if(p, global_airstrike(pos(p):0, pos(p):2, rad, count, delay, pwr));
);

cmd_launcher() -> (
    p = player();
    if(p, run('give ' + p~'name' + ' minecraft:crossbow[minecraft:custom_name=\'{"text":"Ракетница «Град»","color":"gold","bold":true,"italic":false}\',minecraft:enchantment_glint_override=true,minecraft:charged_projectiles=[{id:"minecraft:firework_rocket",count:1}],minecraft:custom_data={as_launcher:1b}] 1'));
);

cmd_targeter() -> (
    p = player();
    if(p, run('give ' + p~'name' + ' minecraft:spyglass[minecraft:custom_name=\'{"text":"Целеуказатель","color":"red","bold":true,"italic":false}\',minecraft:enchantment_glint_override=true,minecraft:custom_data={as_targeter:1b}] 1'));
);

__on_player_uses_item(player, item, hand) -> (
    if(hand != 'mainhand', return());
    
    nbt = item:2;
    if(!nbt, return());
    
    comps = nbt:'components';
    if(!comps, return());
    
    custom_data = comps:'minecraft:custom_data';
    if(!custom_data, return());
    
    if(custom_data:'as_targeter',
        tr = query(player, 'trace', 140, 'blocks');
        if(tr,
            bp = pos(tr);
            global_airstrike(bp:0, bp:2, 16, 14, 6, 4);
            display_title(player, 'actionbar', format('r [АОС] КООРДИНАТЫ ПЕРЕДАНЫ // ','e '+floor(bp:0)+', '+floor(bp:2)), 0, 40, 10);
            sound('ui.button.click', pos(player), 1, 1.5, 'player');
        ,
            display_title(player, 'actionbar', format('r [АОС] ЦЕЛЬ ВНЕ ЗОНЫ ДОСЯГАЕМОСТИ'), 0, 30, 5);
        );
        return('cancel');
    );
    
    if(custom_data:'as_launcher',
        tr = query(player, 'trace', 150, 'blocks');
        sp = pos(player);
        sx = sp:0; sy = sp:1 + 1.5; sz = sp:2;
        
        if(tr,
            bp = pos(tr);
            tx = bp:0; ty = bp:1; tz = bp:2;
        ,
            lv = query(player, 'look');
            tx = sx + lv:0 * 90;
            tz = sz + lv:2 * 90;
            ty = top('terrain', floor(tx), 0, floor(tz));
        );
        
        dist = sqrt((tx - sx)^2 + (tz - sz)^2);
        steps = max(10, min(40, floor(dist / 3.5)));
        arc = max(6, dist * 0.22);
        
        run('shake ' + player~'name' + ' 0.6 8 2');
        sound('entity.firework_rocket.launch', sp, 2.0, 0.6, 'player');
        global_as_curve_rocket(sx, sy, sz, tx, ty, tz, arc, steps, 4);
        
        display_title(player, 'actionbar', format('g [РАКЕТНИЦА] ПУСК ПРОИЗВЕДЁН!'), 0, 20, 5);
        return('cancel');
    );
);
