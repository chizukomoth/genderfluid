__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

global_cd = {};

__on_player_uses_item(p, item, hand) -> (
    if(hand != 'mainhand', return());
    nbt = item:2;
    if(!nbt, return());
    comps = nbt:'components';
    if(!comps, return());
    data = comps:'minecraft:custom_data';
    if(!data, return());
    
    n = p~'name';
    pos_p = pos(p);
    head_pos = pos_p + [0, 1.5, 0];
    
    if(data:'fun_cigar', (
        if(tick_time() < (global_cd:n || 0), return('cancel'));
        global_cd:n = tick_time() + 40;
        
        schedule(10, _(pos_p, head_pos) -> (
            particle('campfire_cosy_smoke', head_pos, 20, 0.2, 0.2, 0.2, 0.05);
            particle('ash', head_pos, 10, 0.1, 0.1, 0.1, 0.01);
            sound('entity.pufferfish.blow_out', pos_p, 1.0, 0.5, 'player');
            sound('block.fire.extinguish', pos_p, 0.5, 1.5, 'player');
        ), pos_p, head_pos);
    ));
    
    if(data:'new_year_gift', (
        name_comp = comps:'minecraft:custom_name';
        
        if(name_comp, (
            display_name = str(name_comp);
            if(!(lower(display_name) ~ lower(n)), (
                display_title(p, 'actionbar', format('c [ПОДАРОК] ', 'w Этот подарок не для вас!'), 0, 40, 5);
                sound('entity.villager.no', pos_p, 1.0, 1.0, 'player');
                return('cancel');
            ));
        ));
        
        sound('entity.firework_rocket.launch', pos_p, 1.0, 1.0, 'player');
        sound('ui.toast.challenge_complete', pos_p, 1.0, 1.0, 'player');
        particle('totem_of_undying', head_pos, 50, 0.5, 0.5, 0.5, 0.1);
        particle('firework', head_pos, 20, 1, 1, 1, 0.1);
        
        slot = p~'selected_slot';
        inventory_set(p, slot, item:1 - 1, item:0, item:2);
        
        run('give ' + n + ' minecraft:cookie ' + (16 + rand(16)));
        run('give ' + n + ' minecraft:diamond ' + (4 + rand(12)));
        
        if(rand(10) == 0, run('give ' + n + ' minecraft:netherite_scrap ' + (1 + rand(3))));
        if(rand(20) == 0, run('give ' + n + ' minecraft:enchanted_golden_apple ' + (1 + rand(2))));
        if(rand(100) == 0, (
            run('give ' + n + ' minecraft:elytra 1');
            run('tellraw @a {"text":"' + n + ' выбил Элитры из новогоднего подарка!","color":"gold"}');
        ));
        
        display_title(p, 'actionbar', format('a [ПОДАРОК] ', 'e Подарок успешно открыт!'), 0, 40, 5);
        return('cancel');
    ));
);
