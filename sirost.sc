__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'give_vial'
    },
    'command_permission' -> 'ops'
};

global_infected = {};

give_vial() -> (
    p = player();
    if(!p, return());
    run('give ' + p~'name' + ' minecraft:splash_potion[minecraft:custom_name={text:"Флакон сырости",color:"#7A7D82",italic:false},minecraft:lore=[{text:"Мутная затхлая вода из глубоких пещер",color:"#4E5054",italic:false}],minecraft:potion_contents={custom_color:3553597},minecraft:custom_data={sirost_vial:1b}] 1')
);

is_sirost_vial(it) -> (
    it != null && it:2 != null && it:2:'components':'minecraft:custom_data':'sirost_vial' == 1
);

infect(ent) -> (
    if(!ent || ent~'removed' || 0 >= ent~'health', return());
    if(ent~'type' == 'player' && (ent~'gamemode_id' == 1 || ent~'gamemode_id' == 3), return());
    uid = ent~'uuid';
    if(has(global_infected, uid), return());
    t = tick_time();
    global_infected:uid = [ent, t + 360, t + 960, false, pos(ent)]
);

sirost_splash(ent) -> (
    c = pos(ent);
    particle('ash', [c:0, c:1 + 0.5, c:2], 45, 1.6, 0.5, 1.6, 0.01);
    particle('smoke', [c:0, c:1 + 0.4, c:2], 18, 1.2, 0.3, 1.2, 0.02);
    sound('entity.splash_potion.break', c, 0.9, 0.7, 'player');
    for(entity_area('living', c, [3.8, 2.5, 3.8]), target = _;
        tp = pos(target);
        dist = sqrt((tp:0 - c:0)^2 + (tp:1 - c:1)^2 + (tp:2 - c:2)^2);
        if(3.5 >= dist, infect(target))
    )
);

__on_player_uses_item(p, it, h) -> (
    if(it != null && it:0 == 'glass_bottle',
        tr = query(p, 'trace', 4.5, 'liquids', 'blocks');
        if(tr,
            bname = str(block(tr));
            if(bname == 'water' || bname == 'water_cauldron',
                bp = pos(tr);
                bm = biome(bp);
                is_cave_bm = (bm == 'dripstone_caves' || bm == 'lush_caves' || bm == 'deep_dark');
                if((55 > bp:1 && !sky_light(bp)) || is_cave_bm,
                    chance = if(is_cave_bm, 45, 35);
                    if(chance > rand(100),
                        schedule(1, _(outer(p), outer(h)) -> (
                            if(!p, return());
                            sl = if(h == 'mainhand', p~'selected_slot', 40);
                            cur = inventory_get(p, sl);
                            if(cur != null && cur:0 == 'potion',
                                if(cur:1 > 1,
                                    inventory_set(p, sl, cur:1 - 1, cur:0, cur:2),
                                    inventory_set(p, sl, 0)
                                );
                                run('give ' + p~'name' + ' minecraft:splash_potion[minecraft:custom_name={text:"Флакон сырости",color:"#7A7D82",italic:false},minecraft:lore=[{text:"Мутная затхлая вода из глубоких пещер",color:"#4E5054",italic:false}],minecraft:potion_contents={custom_color:3553597},minecraft:custom_data={sirost_vial:1b}] 1');
                                sound('block.brewing_stand.brew', pos(p), 0.6, 0.8, 'player');
                                display_title(p, 'actionbar', format('#7A7D82 Вы набрали мутную пещерную воду'), 0, 30, 5)
                            )
                        ))
                    )
                )
            )
        );
        return()
    );
    if(is_sirost_vial(it),
        schedule(1, _(outer(p)) -> (
            if(!p, return());
            c = [pos(p):0, pos(p):1 + p~'eye_height', pos(p):2];
            pot = first(entity_area('*', c, [3, 3, 3]), (_~'type' == 'splash_potion' || _~'type' == 'potion') && 3 >= _~'age');
            if(pot, entity_event(pot, 'on_removed', 'sirost_splash'))
        ))
    )
);

__on_player_jumps(p) -> (
    uid = p~'uuid';
    if(has(global_infected, uid) && global_infected:uid:3 && rand(4) == 0,
        sound('block.bone_block.step', pos(p), 0.6, 0.7, 'player');
        display_title(p, 'actionbar', format('#6E6E6E Колени хрустнули от сырости'), 0, 20, 5)
    )
);

__on_player_finishes_using_item(p, it, h) -> (
    if(it != null && (it:0 == 'milk_bucket' || it:0 == 'mushroom_stew' || it:0 == 'rabbit_stew' || it:0 == 'suspicious_stew'),
        uid = p~'uuid';
        if(has(global_infected, uid),
            delete(global_infected, uid);
            sound('entity.generic.drink', pos(p), 0.6, 1.2, 'player');
            display_title(p, 'actionbar', format('#999999 Вы согрелись, сырость отступила'), 0, 30, 5)
        )
    )
);

__on_tick() -> (
    t = tick_time();
    if(t % 20 != 0 || length(global_infected) == 0, return());
    for(pairs(global_infected), pair = _;
        uid = pair:0;
        data = pair:1;
        ent = data:0;
        reveal_t = data:1;
        end_t = data:2;
        shown = data:3;
        last_pos = data:4;
        if(!ent || ent~'removed' || 0 >= ent~'health' || t >= end_t || ent~'dimension' == 'the_nether',
            if(ent && !ent~'removed' && ent~'type' == 'player' && shown,
                msg = if(ent~'dimension' == 'the_nether', '#FFD166 Сухой жар Незера высушил сырость', '#888888 Иммунитет поборол сырость');
                display_title(ent, 'actionbar', format(msg), 0, 30, 5)
            );
            delete(global_infected, uid),
            c = pos(ent);
            warm_blk = first(rect(floor(c:0), floor(c:1), floor(c:2), 2, 1, 2), (block(_) == 'campfire' || block(_) == 'soul_campfire' || block(_) == 'furnace' || block(_) == 'blast_furnace') && block_state(_, 'lit') == 'true');
            if(warm_blk,
                end_t = end_t - 100;
                particle('cloud', [c:0, c:1 + 1.0, c:2], 4, 0.25, 0.4, 0.25, 0.02);
                if(ent~'type' == 'player' && rand(2) == 0,
                    display_title(ent, 'actionbar', format('#FFD166 Тепло огня прогоняет сырость...'), 0, 20, 5)
                )
            );
            if(weather() != 'clear' && sky_light(c) > 10 && rand(3) == 0,
                end_t = end_t + 40
            );
            if(t % 60 == 0,
                for(entity_area('living', c, [1.5, 1.5, 1.5]), near = _;
                    if(near~'uuid' != uid && !has(global_infected, near~'uuid') && rand(10) == 0,
                        infect(near)
                    )
                )
            );
            if(t >= reveal_t,
                if(!shown,
                    shown = true;
                    if(ent~'type' == 'player',
                        display_title(ent, 'actionbar', format('#7A7D82 От сырости слегка запершило в горле...'), 0, 35, 5)
                    )
                );
                particle('ash', [c:0, c:1 + 1.1, c:2], 3, 0.25, 0.35, 0.25, 0.005);
                moved = sqrt((c:0 - last_pos:0)^2 + (c:2 - last_pos:2)^2);
                if(0.1 > moved && t % 80 == 0 && rand(4) == 0,
                    bp = [floor(c:0), floor(c:1), floor(c:2)];
                    under = str(block([bp:0, bp:1 - 1, bp:2]));
                    if(air(bp) && (under == 'dirt' || under == 'grass_block' || under == 'stone' || under == 'deepslate' || under == 'cobblestone'),
                        mush = if(rand(2) == 0, 'brown_mushroom', 'red_mushroom');
                        set(bp, mush);
                        sound('block.fungus.place', bp, 0.5, 1.1, 'player')
                    )
                );
                if(t % 100 == 0,
                    sound('entity.panda.sneeze', c, 0.45, 0.85, 'player');
                    particle('ash', [c:0, c:1 + 1.4, c:2], 8, 0.2, 0.2, 0.2, 0.04);
                    modify(ent, 'effect', 'mining_fatigue', 40, 0, false, false);
                    if(ent~'type' == 'player',
                        modify(ent, 'pitch', ent~'pitch' + 6);
                        modify(ent, 'motion', [ent~'motion':0, 0.18, ent~'motion':2]);
                        if(rand(2) == 0,
                            display_title(ent, 'actionbar', format('#6E6E6E Апчхи! Лёгкий озноб от сырости'), 0, 25, 5)
                        )
                    )
                )
            );
            global_infected:uid = [ent, reveal_t, end_t, shown, c]
        )
    )
);
