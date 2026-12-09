__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'give_all',
        'here <rad> <count> <delay> <pwr>' -> 'airstrike_here',
        'at <x> <z> <rad> <count> <delay> <pwr>' -> 'airstrike'
    },
    'arguments' -> {
        'x' -> {'type' -> 'int'},
        'z' -> {'type' -> 'int'},
        'rad' -> {'type' -> 'int', 'min' -> 4, 'max' -> 80},
        'count' -> {'type' -> 'int', 'min' -> 1, 'max' -> 60},
        'delay' -> {'type' -> 'int', 'min' -> 1, 'max' -> 40},
        'pwr' -> {'type' -> 'int', 'min' -> 1, 'max' -> 12}
    },
    'command_permission' -> 'ops'
};

global_cd_launcher = {};
global_cd_targeter = {};

give_all() -> (
    p = player();
    if(!p, return());
    nm = p~'name';
    run('give ' + nm + ' minecraft:spyglass[minecraft:custom_name={"text":"Целеуказатель","color":"red","italic":false},minecraft:lore=[{"text":"ПКМ — запросить авиаудар по точке","color":"gray","italic":false}],minecraft:enchantment_glint_override=true,minecraft:custom_data={as_targeter:1b}] 1');
    run('give ' + nm + ' minecraft:crossbow[minecraft:custom_name={"text":"Ракетница «Град»","color":"gold","italic":false},minecraft:lore=[{"text":"ПКМ — одиночный пуск","color":"gray","italic":false},{"text":"Shift + ПКМ — залп из 5 ракет","color":"yellow","italic":false}],minecraft:enchantment_glint_override=true,minecraft:charged_projectiles=[{id:"minecraft:firework_rocket",count:1}],minecraft:custom_data={as_launcher:1b}] 1')
);

as_boom(rx, ry, rz, pwr) -> (
    p = max(1, pwr || 4);
    sound('entity.generic.explode', [rx, ry, rz], 3.5, 0.5, 'player');
    sound('entity.dragon_fireball.explode', [rx, ry, rz], 3.0, 0.6, 'player');
    particle('explosion_emitter', [rx, ry + 1, rz], max(1, floor(p / 2)), 1.5, 1.0, 1.5, 0);
    particle('campfire_signal_smoke', [rx, ry + 1, rz], 25, 2.5, 1.5, 2.5, 0.03);
    particle('lava', [rx, ry + 1, rz], 20, 2.0, 1.0, 2.0, 0.12);
    spawn('firework_rocket', [rx, ry + 1.5, rz], '{LifeTime:0,FireworksItem:{id:"minecraft:firework_rocket",count:1,components:{"minecraft:fireworks":{flight_duration:1,explosions:[{shape:"large_ball",colors:[I;16711680,16753920,16776960],fade_colors:[I;16711680],has_trail:true,has_twinkle:true}]}}}}');
    run('shake at ' + floor(rx) + ' ' + floor(ry) + ' ' + floor(rz) + ' ' + (p * 12) + ' ' + (round(p * 0.45 * 100) / 100) + ' 18 2');

    for(entity_area('living', [rx, ry, rz], [p * 2.2, p * 2.2, p * 2.2]), ent = _;
        ep = pos(ent);
        dx = ep:0 - rx;
        dz = ep:2 - rz;
        dist = max(0.1, sqrt(dx^2 + dz^2));
        if((p * 2.2) >= dist,
            if(ent~'type' == 'player',
                modify(ent, 'motion', [dx/dist * 1.4, 0.8, dz/dist * 1.4]),
                modify(ent, 'motion', [dx/dist * 1.1, 0.65, dz/dist * 1.1])
            );
            dmg = round(p * 5.5 * (1 - dist / (p * 2.8)));
            if(dmg > 0,
                ename = if(ent~'type' == 'player', ent~'name', ent~'uuid');
                run('damage ' + ename + ' ' + dmg + ' minecraft:explosion')
            )
        )
    );

    debris = 0;
    for(sphere(rx, ry, rz, p), bp = _;
        bname = str(block(bp));
        if(bname != 'air' && bname != 'water' && bname != 'lava' && bname != 'bedrock' && bname != 'end_portal_frame' && !(bname ~ 'command_block'),
            d3 = sqrt((bp:0 - rx)^2 + (bp:1 - ry)^2 + (bp:2 - rz)^2);
            if(12 > debris && d3 > (p - 1.3) && rand(5) == 0 && !block_data(bp),
                debris += 1;
                set(bp, 'air');
                fb = spawn('falling_block', [bp:0 + 0.5, bp:1 + 0.5, bp:2 + 0.5], '{BlockState:{Name:"minecraft:' + bname + '"},Time:1,DropItem:0b}');
                if(fb,
                    vx = (bp:0 - rx) * 0.16 + (rand(0.2) - 0.1);
                    vz = (bp:2 - rz) * 0.16 + (rand(0.2) - 0.1);
                    modify(fb, 'motion', [vx, 0.45 + rand(0.35), vz])
                ),
                if(d3 > (p - 1.1) && rand(3) == 0, set(bp, 'magma_block'), set(bp, 'air'))
            )
        )
    );

    for(range(p * 2),
        fx = floor(rx + rand(p * 2) - p);
        fz = floor(rz + rand(p * 2) - p);
        fy = top('terrain', fx, floor(ry) + 4, fz);
        if(air([fx, fy, fz]) && !air([fx, fy - 1, fz]), set([fx, fy, fz], 'fire'))
    )
);

as_curve_rocket(sx, sy, sz, tx, ty, tz, arc, steps, pwr) -> (
    st = max(5, steps || 22);
    mx = (sx + tx) / 2 + (rand(30) - 15);
    my = max(sy, ty) + max(5, arc || 25);
    mz = (sz + tz) / 2 + (rand(30) - 15);
    sound('entity.phantom.swoop', [tx, ty + 15, tz], 2.2, 0.5, 'player');
    sound('entity.firework_rocket.launch', [sx, sy, sz], 2.2, 0.75, 'player');
    loop(st + 1, i = _;
        schedule(i, _(outer(sx), outer(sy), outer(sz), outer(mx), outer(my), outer(mz), outer(tx), outer(ty), outer(tz), outer(st), outer(i), outer(pwr)) -> (
            t = i / st;
            u = 1 - t;
            nx = u*u*sx + 2*u*t*mx + t*t*tx;
            ny = u*u*sy + 2*u*t*my + t*t*ty;
            nz = u*u*sz + 2*u*t*mz + t*t*tz;
            particle('flame', [nx, ny, nz], 6, 0.12, 0.12, 0.12, 0.02);
            particle('lava', [nx, ny, nz], 2, 0.08, 0.08, 0.08, 0.03);
            particle('campfire_signal_smoke', [nx, ny, nz], 4, 0.18, 0.18, 0.18, 0.01);
            particle('end_rod', [nx, ny, nz], 1, 0.04, 0.04, 0.04, 0);
            if(i == st, as_boom(tx, ty, tz, pwr))
        ))
    )
);

airstrike(x, z, rad, count, delay, pwr) -> (
    cx = floor(x);
    cz = floor(z);
    cy = top('terrain', cx, 0, cz);
    r = max(4, rad || 16);
    cnt = max(1, count || 14);
    del = max(1, delay || 6);
    pw = max(1, pwr || 4);
    run('execute as @a at @s run playsound aeterna:aeterna.agru_warning master @s ~ ~ ~ 1 1');
    run('execute as @a at @s run playsound compsystem:warn-sky master @s ~ ~ ~ 1 1');
    run('tellraw @a ["",{"text":"[АОС] ","color":"red"},{"text":"Ожидается авиаудар по координатам: ","color":"white"},{"text":"X: ' + cx + ', Z: ' + cz + '","color":"yellow"},{"text":". Покиньте зону прилёта!","color":"white"}]');
    loop(16, w = _;
        schedule(w * 5, _(outer(cx), outer(cy), outer(cz), outer(r), outer(w)) -> (
            for(range(0, 360, 15), ang = _;
                px = cx + cos(ang) * r;
                pz = cz + sin(ang) * r;
                py = top('terrain', floor(px), 0, floor(pz)) + 0.3;
                particle('flame', [px, py, pz], 1, 0, 0, 0, 0)
            );
            for(range(0, 35, 2), h = _;
                particle('end_rod', [cx + 0.5, cy + h, cz + 0.5], 1, 0, 0, 0, 0)
            );
            if(w % 3 == 0, run('shake at ' + cx + ' ' + cy + ' ' + cz + ' 50 0.45 12 1'))
        ))
    );
    loop(cnt, i = _;
        schedule(80 + i * del + floor(rand(3)), _(outer(cx), outer(cz), outer(r), outer(pw)) -> (
            ang = rand(360);
            dist = sqrt(rand(1000) / 1000) * r;
            tx = cx + cos(ang) * dist;
            tz = cz + sin(ang) * dist;
            ty = top('terrain', floor(tx), 0, floor(tz));
            sx = tx + (rand(50) - 25);
            sz = tz + (rand(50) - 25);
            sy = ty + 75;
            as_curve_rocket(sx, sy, sz, tx, ty, tz, 15, 22, pw)
        ))
    )
);

airstrike_here(rad, count, delay, pwr) -> (
    p = player() || player('all'):0;
    if(p, airstrike(pos(p):0, pos(p):2, rad, count, delay, pwr))
);

__on_player_uses_item(p, it, h) -> (
    if(it == null || it:2 == null, return());
    cd = it:2:'components':'minecraft:custom_data';
    if(cd == null, return());
    n = p~'name';
    t = tick_time();

    if(cd:'as_targeter' == 1,
        rem = (global_cd_targeter:n || 0) - t;
        if(rem > 0,
            display_title(p, 'actionbar', format('#FF5555 Связь со штабом: ', '#FFFFFF ' + str('%.1fs', rem/20)), 0, 20, 5);
            sound('block.dispenser.fail', pos(p), 0.7, 1.2, 'player');
            return('cancel')
        );
        tr = query(p, 'trace', 140, 'blocks');
        if(tr,
            global_cd_targeter:n = t + 300;
            bp = pos(tr);
            airstrike(bp:0, bp:2, 16, 14, 6, 4);
            display_title(p, 'actionbar', format('#FF5555 [АОС] Координаты переданы // ', '#FFD166 ' + floor(bp:0) + ', ' + floor(bp:2)), 0, 40, 10);
            sound('ui.button.click', pos(p), 1, 1.5, 'player'),
            display_title(p, 'actionbar', format('#FF5555 [АОС] Цель вне зоны досягаемости'), 0, 30, 5)
        );
        return('cancel')
    );

    if(cd:'as_launcher' == 1,
        rem = (global_cd_launcher:n || 0) - t;
        if(rem > 0,
            display_title(p, 'actionbar', format('#FFD166 Перезарядка «Града»: ', '#FFFFFF ' + str('%.1fs', rem/20)), 0, 20, 5);
            sound('block.dispenser.fail', pos(p), 0.7, 1.0, 'player');
            return('cancel')
        );
        tr = query(p, 'trace', 150, 'blocks');
        sp = pos(p);
        sx = sp:0;
        sy = sp:1 + 1.5;
        sz = sp:2;
        if(tr,
            bp = pos(tr);
            tx = bp:0;
            ty = bp:1;
            tz = bp:2,
            lv = query(p, 'look');
            tx = sx + lv:0 * 90;
            ty = top('terrain', floor(tx), 0, floor(sz + lv:2 * 90));
            tz = sz + lv:2 * 90
        );
        dist = sqrt((tx - sx)^2 + (tz - sz)^2);
        steps = max(10, min(40, floor(dist / 3.5)));
        arc = max(6, dist * 0.22);

        if(p~'sneaking',
            global_cd_launcher:n = t + 80;
            run('shake ' + n + ' 1.1 14 2');
            display_title(p, 'actionbar', format('#FFD166 [ГРАД] ЗАЛПОВЫЙ ПУСК (5 РАКЕТ)'), 0, 25, 5);
            loop(5, k = _;
                schedule(k * 3, _(outer(sx), outer(sy), outer(sz), outer(tx), outer(tz), outer(arc), outer(steps)) -> (
                    ox = tx + (rand(14) - 7);
                    oz = tz + (rand(14) - 7);
                    oy = top('terrain', floor(ox), 0, floor(oz));
                    sound('entity.firework_rocket.launch', [sx, sy, sz], 2.0, 0.55 + rand(0.15), 'player');

as_curve_rocket(sx, sy, sz, ox, oy, oz, arc + rand(6), steps, 4)
))
),
global_cd_launcher:n = t + 24;
run('shake ' + n + ' 0.6 8 2');
sound('entity.firework_rocket.launch', sp, 2.0, 0.6, 'player');
as_curve_rocket(sx, sy, sz, tx, ty, tz, arc, steps, 4);
display_title(p, 'actionbar', format('#72EFDD [ГРАД] Одиночный пуск'), 0, 20, 5)
);
return('cancel')
)
);as_curve_rocket(sx, sy, sz, tx, ty, tz, arc, steps, pwr) -> (
    st = max(5, steps || 22);
    mx = (sx + tx) / 2 + (rand(30) - 15);
    my = max(sy, ty) + max(5, arc || 25);
    mz = (sz + tz) / 2 + (rand(30) - 15);
    sound('entity.phantom.swoop', [tx, ty + 15, tz], 2.2, 0.5, 'player');
    sound('entity.firework_rocket.launch', [sx, sy, sz], 2.2, 0.75, 'player');
    loop(st + 1, i = _;
        schedule(i, _(outer(sx), outer(sy), outer(sz), outer(mx), outer(my), outer(mz), outer(tx), outer(ty), outer(tz), outer(st), outer(i), outer(pwr)) -> (
            t = i / st;
            u = 1 - t;
            nx = u*u*sx + 2*u*t*mx + t*t*tx;
            ny = u*u*sy + 2*u*t*my + t*t*ty;
            nz = u*u*sz + 2*u*t*mz + t*t*tz;
            particle('flame', [nx, ny, nz], 6, 0.12, 0.12, 0.12, 0.02);
            particle('lava', [nx, ny, nz], 2, 0.08, 0.08, 0.08, 0.03);
            particle('campfire_signal_smoke', [nx, ny, nz], 4, 0.18, 0.18, 0.18, 0.01);
            particle('end_rod', [nx, ny, nz], 1, 0.04, 0.04, 0.04, 0);
            if(i == st, as_boom(tx, ty, tz, pwr))
        ))
    )
);

airstrike(x, z, rad, count, delay, pwr) -> (
    cx = floor(x);
    cz = floor(z);
    cy = top('terrain', cx, 0, cz);
    r = max(4, rad || 16);
    cnt = max(1, count || 14);
    del = max(1, delay || 6);
    pw = max(1, pwr || 4);
    run('execute as @a at @s run playsound aeterna:aeterna.agru_warning master @s ~ ~ ~ 1 1');
    run('execute as @a at @s run playsound compsystem:warn-sky master @s ~ ~ ~ 1 1');
    run('tellraw @a ["",{"text":"[АОС] ","color":"red"},{"text":"Ожидается авиаудар по координатам: ","color":"white"},{"text":"X: ' + cx + ', Z: ' + cz + '","color":"yellow"},{"text":". Покиньте зону прилёта!","color":"white"}]');
    loop(16, w = _;
        schedule(w * 5, _(outer(cx), outer(cy), outer(cz), outer(r), outer(w)) -> (
            for(range(0, 360, 15), ang = _;
                px = cx + cos(ang) * r;
                pz = cz + sin(ang) * r;
                py = top('terrain', floor(px), 0, floor(pz)) + 0.3;
                particle('flame', [px, py, pz], 1, 0, 0, 0, 0)
            );
            for(range(0, 35, 2), h = _;
                particle('end_rod', [cx + 0.5, cy + h, cz + 0.5], 1, 0, 0, 0, 0)
            );
            if(w % 3 == 0, run('shake at ' + cx + ' ' + cy + ' ' + cz + ' 50 0.45 12 1'))
        ))
    );
    loop(cnt, i = _;
        schedule(80 + i * del + floor(rand(3)), _(outer(cx), outer(cz), outer(r), outer(pw)) -> (
            ang = rand(360);
            dist = sqrt(rand(1000) / 1000) * r;
            tx = cx + cos(ang) * dist;
            tz = cz + sin(ang) * dist;
            ty = top('terrain', floor(tx), 0, floor(tz));
            sx = tx + (rand(50) - 25);
            sz = tz + (rand(50) - 25);
            sy = ty + 75;
            as_curve_rocket(sx, sy, sz, tx, ty, tz, 15, 22, pw)
        ))
    )
);

airstrike_here(rad, count, delay, pwr) -> (
    p = player() || player('all'):0;
    if(p, airstrike(pos(p):0, pos(p):2, rad, count, delay, pwr))
);

__on_player_uses_item(p, it, h) -> (
    if(it == null || it:2 == null, return());
    cd = it:2:'components':'minecraft:custom_data';
    if(cd == null, return());
    n = p~'name';
    t = tick_time();
    if(cd:'as_targeter' == 1,
        rem = (global_cd_targeter:n || 0) - t;
        if(rem > 0,
            display_title(p, 'actionbar', format('#FF5555 Связь со штабом: ', '#FFFFFF ' + str('%.1fs', rem/20)), 0, 20, 5);
            sound('block.dispenser.fail', pos(p), 0.7, 1.2, 'player');
            return('cancel')
        );
        tr = query(p, 'trace', 140, 'blocks');
        if(tr,
            global_cd_targeter:n = t + 300;
            bp = pos(tr);
            airstrike(bp:0, bp:2, 16, 14, 6, 4);
            display_title(p, 'actionbar', format('#FF5555 [АОС] Координаты переданы // ', '#FFD166 ' + floor(bp:0) + ', ' + floor(bp:2)), 0, 40, 10);
            sound('ui.button.click', pos(p), 1, 1.5, 'player'),
            display_title(p, 'actionbar', format('#FF5555 [АОС] Цель вне зоны досягаемости'), 0, 30, 5)
        );
        return('cancel')
    );
    if(cd:'as_launcher' == 1,
        rem = (global_cd_launcher:n || 0) - t;
        if(rem > 0,
            display_title(p, 'actionbar', format('#FFD166 Перезарядка «Града»: ', '#FFFFFF ' + str('%.1fs', rem/20)), 0, 20, 5);
            sound('block.dispenser.fail', pos(p), 0.7, 1.0, 'player');
            return('cancel')
        );
        tr = query(p, 'trace', 150, 'blocks');
        sp = pos(p);
        sx = sp:0;
        sy = sp:1 + 1.5;
        sz = sp:2;
        if(tr,
            bp = pos(tr);
            tx = bp:0;
            ty = bp:1;
            tz = bp:2,
            lv = query(p, 'look');
            tx = sx + lv:0 * 90;
            ty = top('terrain', floor(tx), 0, floor(sz + lv:2 * 90));
            tz = sz + lv:2 * 90
        );
        dist = sqrt((tx - sx)^2 + (tz - sz)^2);
        steps = max(10, min(40, floor(dist / 3.5)));
        arc = max(6, dist * 0.22);
        if(p~'sneaking',
            global_cd_launcher:n = t + 80;
            run('shake ' + n + ' 1.1 14 2');
            display_title(p, 'actionbar', format('#FFD166 [ГРАД] ЗАЛПОВЫЙ ПУСК (5 РАКЕТ)'), 0, 25, 5);
            loop(5, k = _;
                schedule(k * 3, _(outer(sx), outer(sy), outer(sz), outer(tx), outer(tz), outer(arc), outer(steps)) -> (
                    ox = tx + (rand(14) - 7);
                    oz = tz + (rand(14) - 7);
                    oy = top('terrain', floor(ox), 0, floor(oz));
                    sound('entity.firework_rocket.launch', [sx, sy, sz], 2.0, 0.55 + rand(0.15), 'player');
                    as_curve_rocket(sx, sy, sz, ox, oy, oz, arc + rand(6), steps, 4)
                ))
            ),
            global_cd_launcher:n = t + 24;
            run('shake ' + n + ' 0.6 8 2');
            sound('entity.firework_rocket.launch', sp, 2.0, 0.6, 'player');
            as_curve_rocket(sx, sy, sz, tx, ty, tz, arc, steps, 4);
            display_title(p, 'actionbar', format('#72EFDD [ГРАД] Одиночный пуск'), 0, 20, 5)
        );
        return('cancel')
    )
);
