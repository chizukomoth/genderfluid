__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'cigar' -> 'give_cigar',
        'cure' -> 'cmd_cure'
    },
    'command_permission' -> 2
};

global_smoke_count = {};
global_smoke_timer = {};
global_cancer = {};
global_cough_cd = {};

give_cigar() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:stick[minecraft:max_stack_size=1,minecraft:item_model="minecraft:goat_horn",minecraft:enchantment_glint_override=1b,minecraft:custom_name={text:"Рог-сигара",italic:0b,color:"green"},minecraft:lore=[{text:"Гадээм",italic:0b,color:"dark_gray"}],minecraft:consumable={consume_seconds:0.1,animation:"toot_horn",sound:"minecraft:intentionally_empty",has_consume_particles:0b},minecraft:custom_data={fun_cigar:1b}] 1');
    ));
);

heal_player(p) -> (
    n = p~'name';
    delete(global_cancer, n);
    delete(global_smoke_count, n);
    run('bossbar remove cancer_bar_' + n);
    run('tellraw ' + n + ' [{"text":"[МЕДИЦИНА] ","color":"green","bold":true},{"text":"Вы излечились от рака легких!","color":"white"}]');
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
        if(global_cancer:n, (
            heal_player(p);
        ));
    ));

    nbt = item:2;
    if(!nbt, return());
    comps = nbt:'components';
    if(!comps, return());
    data = comps:'minecraft:custom_data';
    if(!data, return());

    if(data:'fun_cigar', (
        t = tick_time();
        slot = p~'selected_slot';
        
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
            run('tellraw ' + n + ' [{"text":"[ДИАГНОЗ] ","color":"dark_red","bold":true},{"text":"Вы слишком много курили. У вас развился ","color":"white"},{"text":"РАК ЛЕГКИХ!","color":"red","bold":true},{"text":" Выпейте молоко, чтобы вылечиться.","color":"gray"}]');
            sound('entity.wither.spawn', pos(p), 1.0, 0.5, 'player');
        ));
        
        loop(10, (
            i = _;
            schedule(i, _(p, i) -> (
                if(p, (
                    h_pos = pos(p) + [0, 1.4, 0];
                    lk = p~'look';
                    
                    dist = i * 0.4; 
                    
                    sp1 = h_pos + [lk:0 * dist, lk:1 * dist, lk:2 * dist];
                    sp2 = h_pos + [lk:0 * (dist + 0.5), lk:1 * (dist + 0.5), lk:2 * (dist + 0.5)];
                    
                    particle('campfire_cosy_smoke', sp1, 3, 0.1, 0.1, 0.1, 0.01);
                    particle('large_smoke', sp2, 2, 0.1, 0.1, 0.1, 0.01);
                    particle('smoke', sp1, 3, 0.1, 0.1, 0.1, 0.01);
                    particle('dust{"color":[0.15,0.15,0.15],"scale":1.5}', sp2, 2, 0.1, 0.1, 0.1, 0.01);
                    
                    if(i < 3, (
                        tip = h_pos + [lk:0 * 0.3, lk:1 * 0.3, lk:2 * 0.3];
                        particle('flame', tip, 1, 0, 0, 0, 0);
                        particle('ash', tip, 1, 0.1, 0.1, 0.1, 0);
                    ));
                ))
            ), p, i);
        ));
        
        sound('entity.pufferfish.blow_out', pos(p), 1.0, 0.5, 'player');
        sound('block.fire.extinguish', pos(p), 0.5, 1.5, 'player');
        display_title(p, 'actionbar', format('a Затяжка...'), 0, 20, 5);
        
        schedule(2, _(p, slot, nbt) -> (
            if(p, (
                current = inventory_get(p, slot);
                if(!current, inventory_set(p, slot, 1, 'minecraft:stick', nbt));
            ))
        ), p, slot, nbt);
        return('cancel');
    ));
);

__on_tick() -> (
    t = tick_time();
    for(player('all'), (
        p = _;
        n = p~'name';
        if(global_cancer:n && query(p, 'health') > 0, (
            h_pos = pos(p) + [0, 1.2, 0];
            
            if(t % 10 == 0, (
                particle('dust{"color":[0.2,0.4,0.0],"scale":1.0}', h_pos, 2, 0.3, 0.3, 0.3, 0);
                particle('smoke', h_pos, 1, 0.2, 0.2, 0.2, 0.01);
            ));
            
            if(t > (global_cough_cd:n || 0), (
                global_cough_cd:n = t + 60 + rand(60);
                
                display_title(p, 'actionbar', format('4 КАШЕЛЬ ', 'c // Вы отхаркиваете кровь...'), 0, 40, 10);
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
);
