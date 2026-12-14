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

cmd_cure() -> (
    p = player();
    if(p, (
        delete(global_cancer, p~'name');
        delete(global_smoke_count, p~'name');
        display_title(p, 'actionbar', format('a [МЕДИЦИНА] ', 'w Вы излечились от рака легких!'), 0, 40, 5);
        sound('block.beacon.activate', pos(p), 1.0, 2.0, 'player');
    ));
);

__on_player_uses_item(p, item, hand) -> (
    if(hand != 'mainhand', return());
    nbt = item:2;
    if(!nbt, return());
    comps = nbt:'components';
    if(!comps, return());
    data = comps:'minecraft:custom_data';
    if(!data, return());

    if(data:'fun_cigar', (
        n = p~'name';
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
            display_title(p, 'actionbar', format('4 [ДИАГНОЗ] ', 'c У вас развился рак легких!'), 0, 60, 10);
            sound('entity.wither.spawn', pos(p), 1.0, 0.5, 'player');
        ));
        
        for(range(10), _(i) -> (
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
        display_title(p, 'actionbar', format('a *пых* *пых*'), 0, 20, 5);
        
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
    for(player('all'), _(p) -> (
        n = p~'name';
        if(global_cancer:n && query(p, 'health') > 0, (
            h_pos = pos(p) + [0, 1.2, 0];
            
            if(t % 10 == 0, (
                particle('dust{"color":[0.2,0.4,0.0],"scale":1.0}', h_pos, 2, 0.3, 0.3, 0.3, 0);
                particle('smoke', h_pos, 1, 0.2, 0.2, 0.2, 0.01);
            ));
            
            if(t > (global_cough_cd:n || 0), (
                global_cough_cd:n = t + 60 + rand(60);
                
                display_title(p, 'actionbar', format('4 [КАШЕЛЬ] ', 'c Вы кашляете кровью...'), 0, 40, 10);
                sound('entity.player.hurt', pos(p), 1.0, 0.8, 'player');
                sound('entity.husk.ambient', pos(p), 1.0, 1.5, 'player');
                
                modify(p, 'effect', 'blindness', 40, 0, false, false);
                modify(p, 'effect', 'slowness', 40, 2, false, false);
                modify(p, 'effect', 'nausea', 60, 0, false, false);
                
                run('damage ' + n + ' 2 minecraft:magic');
                
                mouth_pos = pos(p) + [0, 1.5, 0];
                for(range(8), _(i) -> (
                    particle('dust{"color":[0.7,0.0,0.0],"scale":1.2}', mouth_pos, 3, 0.2, 0.2, 0.2, 0.05);
                    particle('smoke', mouth_pos, 2, 0.2, 0.2, 0.2, 0.02);
                ));
            ));
        ));
    ));
);
