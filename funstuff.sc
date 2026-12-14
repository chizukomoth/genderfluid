__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'cigar' -> 'give_cigar',
        'cure' -> 'cmd_cure',
        'rock' -> 'cmd_rock'
    },
    'command_permission' -> 2
};

global_smoke_count = {};
global_smoke_timer = {};
global_cancer = {};
global_cough_cd = {};
global_smoking = {};

global_held = {};
global_thrown = {};
global_immune = {};
global_vel = {};
global_visuals = {};

give_cigar() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:stick[minecraft:max_stack_size=1,minecraft:item_model="minecraft:goat_horn",minecraft:enchantment_glint_override=1b,minecraft:custom_name={text:"Рог-сигара",italic:0b,color:"green"},minecraft:lore=[{text:"Гадээм",italic:0b,color:"dark_gray"}],minecraft:consumable={consume_seconds:0.1,animation:"toot_horn",sound:"minecraft:intentionally_empty",has_consume_particles:0b},minecraft:custom_data={fun_cigar:1b}] 1');
    ));
);

cmd_rock() -> (
    p = player();
    if(p, (
        lk = p~'look';
        pos_p = pos(p) + [0, 1.2, 0] + [lk:0 * 1.5, lk:1 * 1.5, lk:2 * 1.5];
        
        hitbox = spawn('interaction', pos_p, '{width:0.6f,height:0.6f,response:1b}');
        if(hitbox, (
            visual = spawn('item_display', pos_p, '{item:{id:"minecraft:stone",count:1},transformation:{scale:[0.3f,0.3f,0.3f]}}');
            if(visual, (
                modify(visual, 'mount', hitbox);
                global_visuals:(hitbox~'uuid') = visual~'uuid';
                sound('block.stone.place', pos_p, 1.0, 1.0, 'player');
            ));
        ));
    ));
);

heal_player(p) -> (
    n = p~'name';
    delete(global_cancer, n);
    delete(global_smoke_count, n);
    delete(global_smoking, n);
    run('bossbar remove cancer_bar_' + n);
    run('title ' + n + ' actionbar {"text":"[МЕДИЦИНА] Вы излечились!","color":"green"}');
    sound('block.beacon.activate', pos(p), 1.0, 2.0, 'player');
);

cmd_cure() -> (
    p = player();
    if(p, heal_player(p));
);

__on_player_uses_item(p, item, hand) -> (
    if(hand != 'mainhand', return());
    n = p~'name';
    
    if(item && item:0 == 'milk_bucket', (
        if(global_cancer:n, (heal_player(p);));
    ));

    nbt = item:2;
    if(nbt, (
        comps = nbt:'components';
        if(comps, (
            data = comps:'minecraft:custom_data';
            if(data && data:'fun_cigar', (
                t = tick_time();
                slot = p~'selected_slot';
                global_smoking:n = t + 5;
                
                if(t > (global_smoke_timer:n || 0) + 2400, (
                    global_smoke_count:n = 1;
                    global_smoke_timer:n = t;
                ), (
                    global_smoke_count:n = (global_smoke_count:n || 1) + 1;
                ));
                
                if(global_smoke_count:n >= 15 && !global_cancer:n, (
                    global_cancer:n = true;
                    run('bossbar add cancer_bar_' + n + ' {"text":"РАК ЛЕГКИХ","color":"red"}');
                    run('bossbar set cancer_bar_' + n + ' max 100');
                    run('bossbar set cancer_bar_' + n + ' value 100');
                    run('bossbar set cancer_bar_' + n + ' players ' + n);
                    run('tellraw ' + n + ' [{"text":"[ДИАГНОЗ] ","color":"dark_red"},{"text":"Вы слишком много курили. У вас развился ","color":"white"},{"text":"РАК ЛЕГКИХ! ","color":"red","bold":true},{"text":"ПОЗДРАВЛЯЕМ!","color":"white"}]');
                    sound('entity.wither.spawn', pos(p), 1.0, 0.5, 'player');
                ));
                
                sound('entity.pufferfish.blow_out', pos(p), 1.0, 0.5, 'player');
                sound('block.fire.extinguish', pos(p), 0.5, 1.5, 'player');
                run('title ' + n + ' actionbar {"text":"*пых* *пых*","color":"green"}');
                
                schedule(2, _(p, slot, nbt) -> (
                    if(p, (
                        current = inventory_get(p, slot);
                        if(!current, inventory_set(p, slot, 1, 'minecraft:stick', nbt));
                    ))
                ), p, slot, nbt);
                return('cancel');
            ));
        ));
    ));

    if(has(global_held, n), (
        uuid = global_held:n;
        hitbox = entity(uuid);
        if(hitbox && !hitbox~'removed', (
            lk = p~'look';
            global_thrown:uuid = n;
            global_vel:uuid = [lk:0 * 1.5, lk:1 * 1.5, lk:2 * 1.5];
            global_immune:uuid = tick_time() + 5;
            
            sound('entity.arrow.shoot', pos(p), 1.0, 0.8, 'player');
            particle('crit', pos(hitbox), 10, 0.2, 0.2, 0.2, 0.1);
        ));
        delete(global_held, n);
        return('cancel');
    ));
    
    if(!item, (
        target = query(p, 'trace', 6.0, 'entities');
        if(target && target~'type' == 'interaction' && has(global_visuals, target~'uuid'), (
            global_held:n = target~'uuid';
            sound('entity.item.pickup', pos(p), 1.0, 1.5, 'player');
            particle('enchanted_hit', pos(target), 10, 0.2, 0.2, 0.2, 0.1);
            return('cancel');
        ));
    ));
);

__on_player_disconnects(p, reason) -> (
    n = p~'name';
    if(has(global_held, n), (delete(global_held, n);));
);

__on_tick() -> (
    t = tick_time();
    
    for(player('all'), _(p) -> (
        n = p~'name';
        
        if(has(global_smoking, n) && global_smoking:n > t, (
            h_pos = pos(p) + [0, 1.4, 0];
            lk = p~'look';
            loop(4, (
                i = _;
                dist = i * 0.4 + rand(3) * 0.1; 
                sp1 = h_pos + [lk:0 * dist, lk:1 * dist, lk:2 * dist];
                particle('campfire_cosy_smoke', sp1, 2, 0.1, 0.1, 0.1, 0.01);
                particle('large_smoke', sp1, 1, 0.1, 0.1, 0.1, 0.01);
                particle('smoke', sp1, 2, 0.1, 0.1, 0.1, 0.01);
                particle('dust{"color":[0.15,0.15,0.15],"scale":1.5}', sp1, 1, 0.1, 0.1, 0.1, 0.01);
            ));
            if(t % 2 == 0, (
                tip = h_pos + [lk:0 * 0.3, lk:1 * 0.3, lk:2 * 0.3];
                particle('flame', tip, 1, 0, 0, 0, 0);
                if(rand(3) == 0, particle('ash', tip, 1, 0.1, 0.1, 0.1, 0));
            ));
        ));
        
        if(global_cancer:n && query(p, 'health') > 0, (
            h_pos = pos(p) + [0, 1.2, 0];
            if(t % 10 == 0, (
                particle('dust{"color":[0.2,0.4,0.0],"scale":1.0}', h_pos, 2, 0.3, 0.3, 0.3, 0);
                particle('smoke', h_pos, 1, 0.2, 0.2, 0.2, 0.01);
            ));
            if(t > (global_cough_cd:n || 0), (
                global_cough_cd:n = t + 60 + rand(60);
                run('title ' + n + ' actionbar {"text":"Кашель... Вы отхаркиваете кровь","color":"red"}');
                sound('entity.player.hurt', pos(p), 1.0, 0.8, 'player');
                sound('entity.husk.ambient', pos(p), 1.0, 1.5, 'player');
                modify(p, 'effect', 'blindness', 40, 0, false, false);
                modify(p, 'effect', 'slowness', 40, 2, false, false);
                modify(p, 'effect', 'nausea', 60, 0, false, false);
                run('damage ' + n + ' 2 minecraft:magic');
                mouth_pos = pos(p) + [0, 1.5, 0];
                loop(8, (
                    particle('dust{"color":[0.7,0.0,0.0],"scale":1.2}', mouth_pos, 3, 0.2, 0.2, 0.2, 0.05);
                    particle('smoke', mouth_pos, 2, 0.2, 0.2, 0.2, 0.02);
                ));
            ));
        ));
    ));
    
    for(global_held, _(n) -> (
        uuid = global_held:n;
        p = player(n);
        if(!p, (delete(global_held, n); return();));
        
        hitbox = entity(uuid);
        if(!hitbox || hitbox~'removed', (delete(global_held, n); return();));
        
        lk = p~'look';
        h_pos = pos(p) + [0, 1.2, 0];
        target_pos = h_pos + [lk:0 * 1.5, lk:1 * 1.5, lk:2 * 1.5];
        
        modify(hitbox, 'pos', target_pos);
        
        if(t % 5 == 0, particle('end_rod', target_pos, 1, 0, 0, 0, 0));
    ));
    
    for(global_thrown, _(uuid) -> (
        owner = global_thrown:uuid;
        hitbox = entity(uuid);
        vis_uuid = global_visuals:uuid;
        vis = entity(vis_uuid);
        
        if(!hitbox || hitbox~'removed' || !vis || vis~'removed', (
            if(hitbox, modify(hitbox, 'remove'));
            if(vis, modify(vis, 'remove'));
            delete(global_visuals, uuid);
            delete(global_thrown, uuid);
            delete(global_immune, uuid);
            delete(global_vel, uuid);
            return();
        ));
        
        vel = global_vel:uuid;
        if(!vel, (delete(global_thrown, uuid); return();));
        
        e_pos = pos(hitbox);
        vel = [vel:0 * 0.98, vel:1 - 0.08, vel:2 * 0.98];
        next_pos = e_pos + vel;
        
        hit_y = false;
        if(vel:1 < 0, (
            hit = raycast([e_pos:0, e_pos:1 - 0.3, e_pos:2], [next_pos:0, next_pos:1 - 0.3, next_pos:2]);
            if(hit, (
                hit_y = true;
                vel:1 = -vel:1 * 0.4;
                if(abs(vel:1) < 0.15, vel:1 = 0);
                next_pos:1 = e_pos:1;
            ));
        ), (
            hit = raycast([e_pos:0, e_pos:1 + 0.3, e_pos:2], [next_pos:0, next_pos:1 + 0.3, next_pos:2]);
            if(hit, (
                hit_y = true;
                vel:1 = -vel:1 * 0.5;
                next_pos:1 = e_pos:1;
            ));
        ));
        
        if(vel:0 != 0, (
            sign_x = if(vel:0 > 0, 0.3, -0.3);
            hit = raycast([e_pos:0 + sign_x, e_pos:1, e_pos:2], [next_pos:0 + sign_x, next_pos:1, next_pos:2]);
            if(hit, (
                vel:0 = -vel:0 * 0.5;
                next_pos:0 = e_pos:0;
            ));
        ));
        
        if(vel:2 != 0, (
            sign_z = if(vel:2 > 0, 0.3, -0.3);
            hit = raycast([e_pos:0, e_pos:1, e_pos:2 + sign_z], [next_pos:0, next_pos:1, next_pos:2 + sign_z]);
            if(hit, (
                vel:2 = -vel:2 * 0.5;
                next_pos:2 = e_pos:2;
            ));
        ));
        
        if(hit_y && vel:1 == 0, (
            vel:0 = vel:0 * 0.8;
            vel:2 = vel:2 * 0.8;
        ));
        
        global_vel:uuid = vel;
        
        speed_sq = vel:0^2 + vel:1^2 + vel:2^2;
        if(speed_sq < 0.01, (
            delete(global_thrown, uuid);
            delete(global_immune, uuid);
            delete(global_vel, uuid);
            return();
        ));
        
        modify(hitbox, 'pos', next_pos);
        modify(vis, 'yaw', vis~'yaw' + 15);
        modify(vis, 'pitch', vis~'pitch' + 15);
        
        if(t > (global_immune:uuid || 0), (
            targets = entity_area('living', next_pos, [1.2, 1.2, 1.2]);
            for(targets, _(t_ent) -> (
                t_uuid = t_ent~'uuid';
                
                if(t_uuid != owner && t_ent~'name' != owner && query(t_ent, 'health') > 0, (
                    item_data = vis~'item';
                    item_id = if(is_map(item_data), item_data:'id', item_data:0);
                    dmg = 2;
                    
                    if(item_id ~ 'sword' || item_id ~ 'axe' || item_id ~ 'trident', (
                        dmg = 10;
                    ), 
                        if(item_id ~ 'stone' || item_id ~ 'cobblestone' || item_id ~ 'deepslate' || item_id ~ '_ore' || item_id ~ 'anvil', (
                            dmg = 5;
                        ))
                    );
                    
                    run('damage @e[uuid=' + t_uuid + ',limit=1] ' + dmg + ' minecraft:thrown');
                    
                    modify(t_ent, 'motion', [vel:0 * 0.5, 0.4, vel:2 * 0.5]);
                    particle('crit', next_pos, 15, 0.3, 0.3, 0.3, 0.2);
                    sound('entity.player.attack_strong', next_pos, 1.0, 1.0, 'player');
                    
                    delete(global_thrown, uuid);
                    delete(global_immune, uuid);
                    delete(global_vel, uuid);
                ));
            ));
        ));
    ));
);
