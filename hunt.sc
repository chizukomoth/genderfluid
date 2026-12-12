__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'start' -> 'cmd_start',
        'stop' -> 'cmd_stop',
        'gear' -> 'cmd_gear',
        'set <key> <val>' -> 'cmd_set'
    },
    'arguments' -> {
        'key' -> {'type' -> 'string', 'suggest' -> ['health', 'retreat', 'damage', 'radius', 'speed']},
        'val' -> {'type' -> 'float', 'min' -> 1.0, 'max' -> 1000.0}
    },
    'command_permission' -> 'ops'
};

global_cfg = {
    'hunter_health' -> 40,
    'retreat_threshold' -> 10,
    'laser_damage' -> 6,
    'attack_radius' -> 35,
    'chase_speed' -> 0.65
};

global_hunt = {
    'active' -> false,
    'hunters' -> []
};

_distance(a, b) -> sqrt((a:0 - b:0)^2 + (a:1 - b:1)^2 + (a:2 - b:2)^2);

_apply_effect(entity, effect, duration, amplifier) -> (
    if(entity && query(entity, 'health') > 0,
        modify(entity, 'effect', effect, duration, amplifier, false, false)
    )
);

cmd_set(key, val) -> (
    p = player();
    if(key == 'health', global_cfg:'hunter_health' = val);
    if(key == 'retreat', global_cfg:'retreat_threshold' = val);
    if(key == 'damage', global_cfg:'laser_damage' = val);
    if(key == 'radius', global_cfg:'attack_radius' = val);
    if(key == 'speed', global_cfg:'chase_speed' = val);
    if(p, print(p, format('#55FFFF [СИСТЕМА] ', '#FFFFFF Параметр ' + key + ' изменен на ' + val)));
);

cmd_gear() -> (
    p = player();
    if(!p, return());
    
    run('give ' + p~'name' + ' minecraft:netherite_sword[' +
        'minecraft:custom_name={text:"Плазменный клинок",color:"aqua",italic:false},' +
        'minecraft:unbreakable={},' +
        'minecraft:custom_data={plasma:1b},' +
        'minecraft:enchantments={levels:{"minecraft:sharpness":5,"minecraft:fire_aspect":2,"minecraft:sweeping_edge":3,"minecraft:mending":1,"minecraft:unbreaking":3}},' +
        'minecraft:attribute_modifiers=[' +
            '{type:"minecraft:attack_damage",id:"hunt:blade_dmg",amount:10,operation:"add_value",slot:"mainhand"},' +
            '{type:"minecraft:attack_speed",id:"hunt:blade_spd",amount:2.0,operation:"add_value",slot:"mainhand"}' +
        '],' +
        'minecraft:enchantment_glint_override=true] 1');
    
    run('give ' + p~'name' + ' minecraft:netherite_helmet[minecraft:unbreakable={},minecraft:attribute_modifiers=[{type:"minecraft:armor",id:"hunt:helm_armor",amount:10,operation:"add_value",slot:"head"},{type:"minecraft:armor_toughness",id:"hunt:helm_tough",amount:5,operation:"add_value",slot:"head"}]] 1');
    run('give ' + p~'name' + ' minecraft:netherite_chestplate[minecraft:unbreakable={},minecraft:attribute_modifiers=[{type:"minecraft:armor",id:"hunt:chest_armor",amount:15,operation:"add_value",slot:"chest"},{type:"minecraft:armor_toughness",id:"hunt:chest_tough",amount:8,operation:"add_value",slot:"chest"}]] 1');
    run('give ' + p~'name' + ' minecraft:netherite_leggings[minecraft:unbreakable={},minecraft:attribute_modifiers=[{type:"minecraft:armor",id:"hunt:legs_armor",amount:12,operation:"add_value",slot:"legs"},{type:"minecraft:armor_toughness",id:"hunt:legs_tough",amount:6,operation:"add_value",slot:"legs"}]] 1');
    run('give ' + p~'name' + ' minecraft:netherite_boots[minecraft:unbreakable={},minecraft:attribute_modifiers=[{type:"minecraft:armor",id:"hunt:boots_armor",amount:8,operation:"add_value",slot:"feet"},{type:"minecraft:armor_toughness",id:"hunt:boots_tough",amount:4,operation:"add_value",slot:"feet"}]] 1');
    
    sound('ui.toast.challenge_complete', pos(p), 1.0, 0.5, 'player');
    print(p, format('#55FFFF [СИСТЕМА] ', '#FFFFFF Снаряжение для выживания выдано.'));
);

cmd_start() -> (
    p = player();
    if(!p, return());
    
    global_hunt:'active' = true;
    base_pos = pos(p);
    
    loop(3, i = _;
        ang = rand(360);
        spawn_pos = [base_pos:0 + cos(ang)*20, base_pos:1 + 20, base_pos:2 + sin(ang)*20];
        
        nbt = '{NoAI:1b,Silent:1b,Invisible:1b,NoGravity:1b,equipment:{head:{id:"minecraft:player_head",count:1},mainhand:{id:"minecraft:crossbow",count:1}}}';
        h = spawn('zombie', spawn_pos, nbt);
        
        if(h, (
            run('attribute ' + h~'uuid' + ' minecraft:max_health base set ' + global_cfg:'hunter_health');
            modify(h, 'health', global_cfg:'hunter_health');
            
            global_hunt:'hunters' = push(global_hunt:'hunters', h~'uuid');
            particle('portal', pos(h), 30, 1, 1, 1, 0.1);
            sound('entity.warden.sonic_boom', pos(h), 1.0, 1.5, 'player');
        ));
    );
    print(p, format('#55FFFF [СИСТЕМА] ', '#FFFFFF Охотники выпущены. Цель в приоритете: Unikat28.'));
);

cmd_stop() -> (
    p = player();
    global_hunt:'active' = false;
    for(global_hunt:'hunters',
        e = entity(_);
        if(e, 
            particle('explosion_emitter', pos(e), 1, 0, 0, 0, 0);
            modify(e, 'remove');
        )
    );
    global_hunt:'hunters' = [];
    if(p, print(p, format('#55FFFF [СИСТЕМА] ', '#FFFFFF Охота остановлена.')));
);

shoot_laser(hunter, target_p) -> (
    h_pos = pos(hunter);
    t_pos = pos(target_p);
    dx = t_pos:0 - h_pos:0;
    dy = (t_pos:1 + 1.0) - (h_pos:1 + 1.5);
    dz = t_pos:2 - h_pos:2;
    dist = sqrt(dx^2 + dy^2 + dz^2);
    
    if(dist > 0.1,
        steps = floor(dist);
        loop(steps, i = _;
            prog = i / steps;
            px = h_pos:0 + dx * prog;
            py = (h_pos:1 + 1.5) + dy * prog;
            pz = h_pos:2 + dz * prog;
            particle('dust{"color":[0.0,1.0,0.8],"scale":1.5}', [px, py, pz], 1, 0, 0, 0, 0);
            particle('electric_spark', [px, py, pz], 1, 0, 0, 0, 0);
        );
        
        sound('entity.warden.sonic_boom', h_pos, 1.0, 2.0, 'player');
        run('damage ' + target_p~'name' + ' ' + global_cfg:'laser_damage' + ' minecraft:magic');
        _apply_effect(target_p, 'slowness', 40, 2);
    );
);

retreat_beam(h_pos) -> (
    loop(30, i = _;
        py = h_pos:1 + i * 0.5;
        particle('end_rod', [h_pos:0, py, h_pos:2], 2, 0.15, 0.1, 0.15, 0.02);
        particle('sculk_soul', [h_pos:0, py, h_pos:2], 1, 0.2, 0.2, 0.2, 0.01);
    );
    sound('entity.enderman.teleport', h_pos, 2.0, 0.5, 'player');
    sound('block.beacon.deactivate', h_pos, 1.0, 1.2, 'player');
    particle('reverse_portal', h_pos, 50, 0.5, 1.0, 0.5, 0.5);
);

__on_tick() -> (
    t = tick_time();
    if(!global_hunt:'active', return());
    
    if(t % 2 != 0, return());
    
    valid_hunters = [];
    
    for(global_hunt:'hunters',
        h = entity(_);
        if(h && !h~'removed',
            h_pos = pos(h);
            current_hp = h~'health';
            
            if(current_hp <= 0,
                particle('explosion', h_pos, 1, 0.5, 0.5, 0.5, 0.1);
                sound('entity.vex.death', h_pos, 1.0, 0.8, 'player');
            ,
                if(current_hp <= global_cfg:'retreat_threshold',
                    retreat_beam(h_pos);
                    modify(h, 'remove');
                ,
                    valid_hunters = push(valid_hunters, _);
                    
                    players = entity_area('player', h_pos, [global_cfg:'attack_radius', global_cfg:'attack_radius', global_cfg:'attack_radius']);
                    target_unikat = null;
                    nearest_p = null;
                    min_dist = 999999;
                    
                    if(players,
                        for(players,
                            p_ent = _;
                            if(p_ent~'gamemode_id' != 1 && p_ent~'gamemode_id' != 3,
                                if(p_ent~'name' == 'Unikat28',
                                    target_unikat = p_ent;
                                ,
                                    p_pos = pos(p_ent);
                                    d = _distance(p_pos, h_pos);
                                    if(d < min_dist,
                                        min_dist = d;
                                        nearest_p = p_ent;
                                    );
                                );
                            )
                        );
                    );
                    
                    if(target_unikat,
                        nearest_p = target_unikat;
                        min_dist = _distance(pos(nearest_p), h_pos);
                    );
                    
                    if(nearest_p,
                        t_pos = pos(nearest_p);
                        dx = t_pos:0 - h_pos:0;
                        dy = (t_pos:1 + 1.5) - h_pos:1;
                        dz = t_pos:2 - h_pos:2;
                        
                        yaw = atan2(-dx, dz) * 180 / pi;
                        pitch = -atan2(dy, sqrt(dx^2 + dz^2)) * 180 / pi;
                        modify(h, 'look', [yaw, pitch]);
                        
                        if(min_dist > 12.0,
                            modify(h, 'motion', [dx/min_dist * global_cfg:'chase_speed', dy/min_dist * (global_cfg:'chase_speed' * 0.6), dz/min_dist * global_cfg:'chase_speed']);
                        , 
                            modify(h, 'motion', [sin(t*0.1)*0.05, 0.05, cos(t*0.1)*0.05]);
                        );
                        
                        if(min_dist < 30.0 && t % 40 == 0,
                            shoot_laser(h, nearest_p);
                        );
                        
                        if(min_dist < 15.0 && t % 60 == 0,
                            sound('entity.vex.ambient', t_pos, 1.0, 0.5, 'player');
                        );
                    ,
                        modify(h, 'motion', [0, 0.05, 0]);
                    );
                );
            );
        );
    );
    global_hunt:'hunters' = valid_hunters;
);

__on_player_attacks_entity(player, target) -> (
    item = query(player, 'holds', 'mainhand');
    if(item,
        comps = item:2:'components';
        if(comps,
            c_data = comps:'minecraft:custom_data';
            if(c_data && c_data:'plasma',
                run('damage ' + target~'name' + ' 5 minecraft:magic');
                particle('electric_spark', pos(target), 10, 0.5, 0.5, 0.5, 0.1);
                sound('entity.lightning_bolt.impact', pos(target), 1.0, 1.2, 'player');
            )
        )
    )
);
