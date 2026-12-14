__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

global_pack = {};
global_unpack = {};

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
        if(data:'sealed', (
            target = data:'gift_for';
            author = data:'gift_from';
            if(p~'name' == target || p~'name' == author || p~'permission_level' >= 2, (
                inv = inventory_new(27, 'Вскрытие подарка');
                contents = comps:'minecraft:bundle_contents';
                if(contents, (
                    i = 0;
                    for(contents, c = _;
                        if(i < 27, (
                            inventory_set(inv, i, c:'count', c:'id', c:'components');
                            i += 1;
                        ))
                    );
                ));
                global_unpack:(p~'name') = {slot: p~'selected_slot', inv: inv};
                inventory_open(p, inv);
            ), (
                display_title(p, 'actionbar', format('c [ПОДАРОК] ', 'w Этот подарок не для вас!'), 0, 40, 5);
                sound('entity.villager.no', pos(p), 1.0, 1.0, 'player');
            ));
            return('cancel');
        ), (
            inv = inventory_new(27, 'Упаковка подарка');
            contents = comps:'minecraft:bundle_contents';
            if(contents, (
                i = 0;
                for(contents, c = _;
                    if(i < 26, (
                        inventory_set(inv, i, c:'count', c:'id', c:'components');
                        i += 1;
                    ))
                );
            ));
            global_pack:(p~'name') = {slot: p~'selected_slot', inv: inv};
            inventory_open(p, inv);
            return('cancel');
        ));
    ));
);

__on_player_closes_screen(p, inv) -> (
    n = p~'name';
    pack_data = global_pack:n;
    if(pack_data && pack_data:'inv' == inv, (
        delete(global_pack, n);
        slot = pack_data:'slot';
        item = inventory_get(p, slot);
        if(!item, return());
        comps = item:2:'components';
        if(!comps, comps = {});
        
        contents = [];
        for(range(26), i = _;
            c = inventory_get(inv, i);
            if(c, (
                entry = {id: c:0, count: c:1};
                if(c:2, put(entry, 'components', c:2));
                contents += entry;
            ))
        );
        
        put(comps, 'minecraft:bundle_contents', contents);
        
        name_tag = inventory_get(inv, 26);
        target = null;
        if(name_tag && name_tag:2, (
            target = name_tag:2:'components':'minecraft:custom_name';
            if(!target, target = name_tag:2:'components':'minecraft:item_name');
        ));
        
        data = comps:'minecraft:custom_data';
        if(!data, data = {});
        put(data, 'sealed', 1b);
        put(data, 'gift_from', n);
        if(target, (
            if(is_map(target), target = target:'text');
            put(data, 'gift_for', str(target));
        ));
        put(comps, 'minecraft:custom_data', data);
        
        if(target, (
            put(comps, 'minecraft:custom_name', {text:"Новогодний Подарок (Для: " + target + ")", color:"red", bold:1b, italic:0b});
        ));
        
        inventory_set(p, slot, 1, item:0, item:2);
        sound('block.ender_chest.close', pos(p), 1.0, 1.0, 'player');
    ));
    
    unpack_data = global_unpack:n;
    if(unpack_data && unpack_data:'inv' == inv, (
        delete(global_unpack, n);
        slot = unpack_data:'slot';
        inventory_set(p, slot, 0, 'air');
        sound('block.ender_chest.close', pos(p), 1.0, 1.0, 'player');
    ));
);
