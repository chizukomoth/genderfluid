__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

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
    
    if(data:'fun_cigar', (
        for(range(30), i = _;
            schedule(i, _(p) -> (
                if(p, (
                    h_pos = pos(p) + [0, 1.5, 0];
                    lk = p~'look';
                    sp = h_pos + [lk:0 * 0.4, lk:1 * 0.4, lk:2 * 0.4];
                    
                    particle('campfire_cosy_smoke', sp, 3, 0.05, 0.05, 0.05, 0.02);
                    particle('large_smoke', sp, 1, 0.1, 0.1, 0.1, 0.01);
                    if(i % 4 == 0, particle('ash', sp, 2, 0.1, 0.1, 0.1, 0.02));
                    if(i % 2 == 0, particle('flame', sp, 1, 0, 0, 0, 0));
                ))
            ), p);
        );
        sound('block.fire.extinguish', pos_p, 0.5, 1.5, 'player');
        display_title(p, 'actionbar', format('a *пых* *пых*'), 0, 40, 5);
    ));
    
    if(data:'new_year_gift', (
        name_comp = comps:'minecraft:custom_name';
        
        if(name_comp, (
            display_name = str(name_comp);
            if(!(lower(display_name) ~ lower(n)) && p~'permission_level' < 2, (
                display_title(p, 'actionbar', format('c [ПОДАРОК] ', 'w Этот подарок не для вас!'), 0, 40, 5);
                sound('entity.villager.no', pos_p, 1.0, 1.0, 'player');
                return('cancel');
            ));
        ));
    ));
);
