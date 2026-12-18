__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'command_permission' -> 'ops',
    'commands' -> {
        'spawn <mode> <profile>' -> '_cmd_spawn_default',
        'spawn <mode> <profile> <pose>' -> '_cmd_spawn',
        'egg' -> '_cmd_egg'
    },
    'arguments' -> {
        'mode' -> {'type' -> 'string', 'suggest' -> ['mimic', 'survivor', 'pvper']},
        'profile' -> {'type' -> 'string'},
        'pose' -> {'type' -> 'string', 'suggest' -> ['standing', 'crouching', 'swimming', 'fall_flying']}
    }
};

global_modes = ['mimic', 'survivor', 'pvper'];
global_manny_mode = {};
global_manny_target = {};
global_last_attack = {};

_cmd_spawn_default(mode, profile) -> (
    _cmd_spawn(mode, profile, 'standing');
);

_cmd_spawn(mode, profile, pose) -> (
    p = player();
    if(!p, return());
    if(!(global_modes ~ mode), (
        print(p, '§cРежим: mimic | survivor | pvper');
        return();
    ));
    if(!pose, pose = 'standing');
    _spawn_mannequin(p, mode, profile, pose);
);

_cmd_egg() -> (
    p = player();
    if(!p, return());
    run('give ' + p~'name' + ' minecraft:egg[minecraft:custom_data={MannequinEgg:1b}] 1');
    print(p, '§aЯйцо призыва выдано.');
);

_spawn_mannequin(player, mode, profile, pose) -> (
    pos = query(player, 'pos');
    prof = if(profile ~ '.*:.*', {'texture' -> profile}, {'name' -> profile});
    e = spawn('mannequin', pos);
    if(!e, e = spawn('minecraft:mannequin', pos));
    if(!e, (
        print(player, '§cНе удалось заспавнить манекена.');
        return();
    ));
    modify(e, 'nbt_merge', {
        'profile' -> prof,
        'Pose' -> pose,
        'pose' -> pose,
        'Mode' -> mode
    });
    put(global_manny_mode, e~'uuid', mode);
    print(player, '§aМанекен §e' + mode + '§a заспавнен.');
);

__on_tick() -> (
    mannequins = entity_selector('@e[type=minecraft:mannequin]');
    if(length(mannequins) == 0, mannequins = entity_selector('@e[type=mannequin]'));
    if(length(mannequins) == 0, return());
    for(mannequins, (
        m = _;
        if(m && !m~'removed', (
            uid = m~'uuid';
            mode = get(global_manny_mode, uid);
            if(!mode, (
                nbt = query(m, 'nbt');
                mode = get(nbt, 'Mode');
            ));
            if(!mode, mode = 'survivor');
            if(mode == 'mimic', _mimic_tick(m));
            if(mode == 'survivor', _survivor_tick(m));
            if(mode == 'pvper', _pvper_tick(m));
            _update_pose(m);
        ));
    ));
);

_update_pose(e) -> (
    pos = query(e, 'pos');
    in_water = (block(pos) == 'water' || block(pos + [0, 0.5, 0]) == 'water');
    has_elytra = _has_elytra(e);
    if(in_water, (
        mot = query(e, 'motion');
        modify(e, 'motion', [mot:0, 0.04, mot:2]);
        modify(e, 'nbt_merge', {'Pose' -> 'swimming', 'pose' -> 'swimming'});
    ), (
        if(has_elytra && !query(e, 'on_ground'), (
            modify(e, 'nbt_merge', {'Pose' -> 'fall_flying', 'pose' -> 'fall_flying'});
        ), (
            if(query(e, 'on_ground') && _is_path_blocked(e), (
                modify(e, 'nbt_merge', {'Pose' -> 'crouching', 'pose' -> 'crouching'});
            ), (
                modify(e, 'nbt_merge', {'Pose' -> 'standing', 'pose' -> 'standing'});
            ));
        ));
    ));
);

_is_path_blocked(e) -> (
    yaw = query(e, 'yaw');
    dir = _yaw_to_dir(yaw);
    pos = query(e, 'pos');
    front = pos + dir * 0.7;
    b = block(front);
    return(b != 'air' && b != 'water' && b != 'lava');
);

_yaw_to_dir(yaw) -> (
    rad = yaw * 3.14159 / 180;
    return([-sin(rad), 0, cos(rad)]);
);

_a_star(start, goal, max_nodes) -> (
    open = [{'pos' -> start, 'g' -> 0, 'f' -> _heuristic(start, goal), 'parent' -> null}];
    closed = {};
    result = [];
    loop(max_nodes, (
        if(length(open) == 0, break());
        best_i = 0;
        best_f = get(open:0, 'f');
        loop(length(open), i = _;
            if(i > 0, (
                cur_f = get(open:i, 'f');
                if(cur_f < best_f, best_f = cur_f; best_i = i);
            ));
        );
        current = open:best_i;
        delete(open, best_i);
        cur_pos = get(current, 'pos');
        if(cur_pos == goal, (
            result = _reconstruct_path(current);
            break();
        ));
        put(closed, str(cur_pos), true);
        neighbors = [
            cur_pos + [1, 0, 0],
            cur_pos + [-1, 0, 0],
            cur_pos + [0, 1, 0],
            cur_pos + [0, -1, 0],
            cur_pos + [0, 0, 1],
            cur_pos + [0, 0, -1]
        ];
        loop(length(neighbors), ni = _;
            nb = neighbors:ni;
            if(_can_stand_at(nb), (
                if(!has(closed, str(nb)), (
                    step_cost = if(nb:1 > cur_pos:1, 1.5, 1);
                    new_g = get(current, 'g') + step_cost;
                    new_f = new_g + _heuristic(nb, goal);
                    existing_idx = null;
                    loop(length(open), oi = _;
                        o = open:oi;
                        if(get(o, 'pos') == nb, (
                            existing_idx = oi;
                            break();
                        ));
                    );
                    if(existing_idx != null, (
                        existing = open:existing_idx;
                        if(new_g < get(existing, 'g'), (
                            put(existing, 'g', new_g);
                            put(existing, 'f', new_f);
                            put(existing, 'parent', current);
                        ));
                    ), (
                        open += {'pos' -> nb, 'g' -> new_g, 'f' -> new_f, 'parent' -> current};
                    ));
                ));
            ));
        );
    ));
    return(result);
);

_heuristic(a, b) -> (
    return(abs(a:0 - b:0) + abs(a:1 - b:1) + abs(a:2 - b:2));
);

_reconstruct_path(node) -> (
    path = [];
    cur = node;
    loop(1000, (
        if(cur == null, break());
        path = [get(cur, 'pos')] + path;
        cur = get(cur, 'parent');
    ));
    return(path);
);

_can_stand_at(pos) -> (
    feet = block(pos);
    head = block(pos + [0, 1, 0]);
    free = ['air', 'cave_air', 'water', 'lava', 'short_grass', 'tall_grass'];
    if(!(free ~ feet), return(false));
    if(!(free ~ head), return(false));
    below = block(pos + [0, -1, 0]);
    if(below == 'air' || below == 'cave_air', return(false));
    return(true);
);

_move_along_path(e, path, speed) -> (
    if(length(path) < 2, return());
    pos = query(e, 'pos');
    next = path:1;
    dx = next:0 + 0.5 - pos:0;
    dy = next:1 - pos:1;
    dz = next:2 + 0.5 - pos:2;
    len = sqrt(dx*dx + dz*dz);
    if(len < 0.1, return());
    vx = (dx / len) * speed;
    vz = (dz / len) * speed;
    mot = query(e, 'motion');
    if(dy > 0.5 && query(e, 'on_ground'), (
        modify(e, 'motion', [vx, 0.42, vz]);
    ), (
        modify(e, 'motion', [vx, mot:1, vz]);
    ));
);

_mimic_tick(m) -> (
    players_list = players();
    nearest = null;
    min_d = 999;
    mpos = query(m, 'pos');
    for(players_list, (
        p = _;
        if(p && !p~'removed', (
            d = _dist(mpos, query(p, 'pos'));
            if(d < min_d, min_d = d; nearest = p);
        ));
    ));
    if(nearest == null || min_d > 30, return());
    target = query(nearest, 'pos');
    goal = [floor(target:0), floor(target:1), floor(target:2)];
    start = [floor(mpos:0), floor(mpos:1), floor(mpos:2)];
    path = _a_star(start, goal, 200);
    if(length(path) > 1, _move_along_path(m, path, 0.15));
    modify(m, 'yaw', query(nearest, 'yaw'));
    modify(m, 'pitch', query(nearest, 'pitch'));
    _copy_equipment(m, nearest);
);

_survivor_tick(m) -> (
    pos = query(m, 'pos');
    items = entity_area('item', pos, [12, 12, 12]);
    if(length(items) > 0, (
        target_item = items:0;
        tpos = query(target_item, 'pos');
        goal = [floor(tpos:0), floor(tpos:1), floor(tpos:2)];
        start = [floor(pos:0), floor(pos:1), floor(pos:2)];
        path = _a_star(start, goal, 150);
        if(length(path) > 1, _move_along_path(m, path, 0.12));
        if(_dist(pos, tpos) < 2, _pickup_item(m, target_item));
    ), (
        if(rand(100) < 5, (
            start = [floor(pos:0), floor(pos:1), floor(pos:2)];
            goal = start + [rand(5)-2, 0, rand(5)-2];
            path = _a_star(start, goal, 100);
            if(length(path) > 1, _move_along_path(m, path, 0.1));
        ));
    ));
    if(rand(300) == 0, _place_sign_near(m));
);

_pickup_item(m, item) -> (
    item_nbt = query(item, 'nbt');
    stack = get(item_nbt, 'Item');
    modify(item, 'remove');
    if(stack != null, (
        id = get(stack, 'id');
        if(id != null, (
            slot = _slot_for_item(id);
            if(slot != null, _equip_item(m, slot, stack));
        ));
    ));
);

_slot_for_item(id) -> (
    if(id ~ '.*helmet.*', return('head'));
    if(id ~ '.*chestplate.*' || id ~ '.*elytra.*', return('chest'));
    if(id ~ '.*leggings.*', return('legs'));
    if(id ~ '.*boots.*', return('feet'));
    if(id ~ '.*sword.*' || id ~ '.*axe.*' || id ~ '.*pickaxe.*' || id ~ '.*shovel.*', return('mainhand'));
    return(null);
);

_equip_item(e, slot, item_stack) -> (
    nbt = query(e, 'nbt');
    equip = get(nbt, 'equipment');
    if(equip == null, equip = {});
    put(equip, slot, item_stack);
    modify(e, 'nbt_merge', {'equipment' -> equip});
);

_pvper_tick(m) -> (
    uid = m~'uuid';
    pos = query(m, 'pos');
    target_entity = null;

    target_name = get(global_manny_target, uid);
    if(target_name == null, (
        nbt = query(m, 'nbt');
        target_name = get(nbt, 'TargetName');
    ));
    if(target_name != null, (
        target_entity = player(target_name);
    ));

    if(target_entity == null, (
        entities = entity_area('living', pos, [15, 15, 15]);
        loop(length(entities), i = _;
            e = entities:i;
            if(e != m, (
                typ = e~'type';
                if(!(typ == 'player' || typ ~ 'mannequin' || typ == 'item' || typ == 'armor_stand'), (
                    target_entity = e;
                    break();
                ));
            ));
        );
    ));

    if(target_entity == null, return());
    if(query(target_entity, 'health') <= 0, return());

    tpos = query(target_entity, 'pos');
    dist = _dist(pos, tpos);

    if(dist > 10 && _has_elytra(m), (
        _fly_with_elytra(m, tpos);
    ), (
        goal = [floor(tpos:0), floor(tpos:1), floor(tpos:2)];
        start = [floor(pos:0), floor(pos:1), floor(pos:2)];
        path = _a_star(start, goal, 200);
        if(length(path) > 1, _move_along_path(m, path, 0.18));
    ));

    if(dist < 3, (
        now = tick_time();
        last = get(global_last_attack, uid);
        if(last == null || now - last >= 20, (
            modify(target_entity, 'health', query(target_entity, 'health') - 2);
            put(global_last_attack, uid, now);
            particle('damage_indicator', tpos + [0, 1, 0], 3, 0.2, 0.2, 0.2, 0.05);
        ));
    ));
);

_has_elytra(e) -> (
    nbt = query(e, 'nbt');
    equip = get(nbt, 'equipment');
    if(equip == null, return(false));
    chest = get(equip, 'chest');
    if(chest == null, return(false));
    return(get(chest, 'id') == 'minecraft:elytra' || get(chest, 'id') == 'elytra');
);

_fly_with_elytra(e, target) -> (
    pos = query(e, 'pos');
    dx = target:0 - pos:0;
    dy = target:1 - pos:1;
    dz = target:2 - pos:2;
    len = sqrt(dx*dx + dy*dy + dz*dz);
    if(len < 0.1, return());
    modify(e, 'nbt_merge', {'FallFlying' -> 1});
    modify(e, 'motion', [(dx/len)*0.6, (dy/len)*0.6, (dz/len)*0.6]);
);

_place_sign_near(m) -> (
    pos = query(m, 'pos');
    loop(3, dy = _ + 1;
        p = pos + [0, dy, 0];
        if(block(p) == 'air', (
            set(p, 'oak_sign', {'front_text' -> {'messages' -> ['"Привет от манекена!"', '""', '""', '""']}});
            break();
        ));
    );
);

_copy_equipment(dst, src) -> (
    src_nbt = query(src, 'nbt');
    src_equip = get(src_nbt, 'equipment');
    if(src_equip == null, return());
    modify(dst, 'nbt_merge', {'equipment' -> src_equip});
);

_dist(a, b) -> (
    dx = a:0 - b:0;
    dy = a:1 - b:1;
    dz = a:2 - b:2;
    return(sqrt(dx*dx + dy*dy + dz*dz));
);

_is_mannequin_egg(item_tuple) -> (
    if(item_tuple:0 != 'minecraft:egg' && item_tuple:0 != 'egg', return(false));
    nbt = item_tuple:2;
    if(nbt == null, return(false));
    custom = get(nbt, 'custom_data');
    if(custom == null, custom = get(nbt, 'minecraft:custom_data'));
    if(custom != null && get(custom, 'MannequinEgg') == 1, return(true));
    comp = get(nbt, 'components');
    if(comp != null, (
        custom = get(comp, 'minecraft:custom_data');
        if(custom == null, custom = get(comp, 'custom_data'));
        if(custom != null && get(custom, 'MannequinEgg') == 1, return(true));
    ));
    return(false);
);

__on_player_uses_item(player, item_tuple, hand) -> (
    if(!_is_mannequin_egg(item_tuple), return());
    _spawn_mannequin(player, 'survivor', query(player, 'name'), 'standing');
    slot = query(player, 'selected_slot');
    cnt = item_tuple:1;
    if(cnt > 1, (
        inventory_set(player, slot, cnt - 1, 'minecraft:egg', item_tuple:2);
    ), (
        inventory_set(player, slot, 0);
    ));
    return('cancel');
);

__on_player_attacks_entity(player, entity) -> (
    if(!entity, return());
    typ = entity~'type';
    if(!(typ ~ 'mannequin'), return());
    uid = entity~'uuid';
    put(global_manny_mode, uid, 'pvper');
    put(global_manny_target, uid, player~'name');
    modify(entity, 'nbt_merge', {'Mode' -> 'pvper', 'TargetName' -> player~'name'});
    print(player, '§cМанекен разозлился!');
);
