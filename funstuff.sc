__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'cigar' -> 'give_cigar',
        'gift' -> 'give_gift'
    },
    'command_permission' -> 2
};

global_screens = {};

give_cigar() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:stick[minecraft:max_stack_size=1,minecraft:item_model="minecraft:goat_horn",minecraft:enchantment_glint_override=1b,minecraft:custom_name={text:"Рог-сигара",italic:0b,color:"green"},minecraft:lore=[{text:"Гадээм",italic:0b,color:"dark_gray"}],minecraft:use_cooldown={seconds:5.0,cooldown_group:"custom:cigar"},minecraft:consumable={consume_seconds:1.5,animation:"toot_horn",sound:"minecraft:intentionally_empty",has_consume_particles:0b},minecraft:custom_data={fun_cigar:1b}] 1');
    ));
);

give_gift() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:paper[minecraft:item_model="minecraft:red_shulker_box",minecraft:max_stack_size=1,minecraft:custom_name={text:"Новогодний Подарок",italic:0b,color:"red",bold:1b},minecraft:custom_data={new_year_gift:1b}] 1');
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
        slot = p~'selected_slot';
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
        sound('entity.pufferfish.blow_out', pos(p), 1.0, 0.5, 'player');
        sound('block.fire.extinguish', pos(p), 0.5, 1.5, 'player');
        display_title(p, 'actionbar', format('a *пых* *пых*'), 0, 40, 5);
        
        schedule(30, _(p, slot, nbt) -> (
            if(p, (
                current = inventory_get(p, slot);
                if(!current, inventory_set(p, slot, 1, 'minecraft:stick', nbt));
            ))
        ), p, slot, nbt);
        return('cancel');
    ));

    if(data:'new_year_gift', (
        n = p~'name';
        if(data:'sealed', (
            target = data:'gift_for';
            author = data:'gift_from';
            if(n == target || n == author || p~'permission_level' >= 2, (
                scr = create_screen(p, 'generic_9x3', 'Распаковка подарка', _(screen, player, action, sdata) -> (
                    if(action == 'close', (
                        n2 = player~'name';
                        gui = global_screens:n2;
                        if(gui && gui:'scr' == screen, (
                            delete(global_screens, n2);
                            slot = gui:'slot';
                            item = inventory_get(player, slot);
                            if(item && item:2, (
                                comps = item:2:'components';
                                if(!comps, comps = {});
                                data = comps:'minecraft:custom_data';
                                if(data && data:'new_year_gift', (
                                    items = [];
                                    for(range(27), i = _,
                                        it = inventory_get(screen, i);
                                        if(it, (
                                            entry = {'id' -> it:0, 'count' -> it:1};
                                            if(it:2, put(entry, 'components', it:2));
                                            items += entry;
                                        ))
                                    );
                                    
                                    if(length(items) == 0, (
                                        inventory_set(player, slot, 0, 'air');
                                        sound('entity.item.pickup', pos(player), 1.0, 1.0, 'player');
                                    ), (
                                        put(data, 'items', items);
                                        put(comps, 'minecraft:custom_data', data);
                                        inventory_set(player, slot, 1, item:0, item:2);
                                    ));
                                ));
                            ));
                        ));
                    ));
                ));
                items = data:'items';
                if(items, (
                    i = 0;
                    for(items, it = _;
                        if(i < 27, (
                            inventory_set(scr, i, it:'count', it:'id', it:'components');
                            i += 1;
                        ))
                    );
                ));
                global_screens:n = {'type' -> 'unpack', 'slot' -> p~'selected_slot', 'scr' -> scr};
            ), (
                display_title(p, 'actionbar', format('c [ПОДАРОК] ', 'w Этот подарок не для вас!'), 0, 40, 5);
                sound('entity.villager.no', pos(p), 1.0, 1.0, 'player');
            ));
            return('cancel');
        ), (
            scr = create_screen(p, 'generic_9x3', 'Упаковка подарка', _(screen, player, action, sdata) -> (
                if(action == 'close', (
                    n2 = player~'name';
                    gui = global_screens:n2;
                    if(gui && gui:'scr' == screen, (
                        delete(global_screens, n2);
                        slot = gui:'slot';
                        item = inventory_get(player, slot);
                        if(item && item:2, (
                            comps = item:2:'components';
                            if(!comps, comps = {});
                            data = comps:'minecraft:custom_data';
                            if(data && data:'new_year_gift', (
                                items = [];
                                for(range(26), i = _,
                                    it = inventory_get(screen, i);
                                    if(it, (
                                        entry = {'id' -> it:0, 'count' -> it:1};
                                        if(it:2, put(entry, 'components', it:2));
                                        items += entry;
                                    ))
                                );
                                
                                put(data, 'items', items);
                                
                                name_tag = inventory_get(screen, 26);
                                if(name_tag && name_tag:2, (
                                    target = name_tag:2:'components':'minecraft:custom_name';
                                    if(!target, target = name_tag:2:'components':'minecraft:item_name');
                                    if(target, (
                                        if(is_map(target), target = target:'text');
                                        put(data, 'sealed', true);
                                        put(data, 'gift_for', str(target));
                                        put(data, 'gift_from', n2);
                                        put(comps, 'minecraft:custom_name', {'text' -> 'Подарок (Для ' + target + ')', 'color' -> 'red', 'bold' -> true, 'italic' -> false});
                                    ));
                                ));
                                
                                put(comps, 'minecraft:custom_data', data);
                                inventory_set(player, slot, 1, item:0, item:2);
                                sound('block.ender_chest.close', pos(player), 1.0, 1.0, 'player');
                            ));
                        ));
                    ));
                ));
            ));
            
            items = data:'items';
            if(items, (
                i = 0;
                for(items, it = _;
                    if(i < 26, (
                        inventory_set(scr, i, it:'count', it:'id', it:'components');
                        i += 1;
                    ))
                );
            ));
            global_screens:n = {'type' -> 'pack', 'slot' -> p~'selected_slot', 'scr' -> scr};
            return('cancel');
        ));
    ));
);
