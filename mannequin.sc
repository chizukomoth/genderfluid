__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'command_permission' -> 'ops',
    'commands' -> {
        'spawn <profile>' -> '_cmd_spawn',
        'spawn <profile> <pose>' -> '_cmd_spawn_pose',
        'egg' -> '_cmd_egg'
    },
    'arguments' -> {
        'profile' -> {'type' -> 'string'},
        'pose' -> {'type' -> 'string', 'suggest' -> ['standing', 'crouching', 'swimming', 'fall_flying']}
    }
};

global_manny_target = {};
global_last_attack = {};
global_manny_hp = {};

_cmd_spawn(profile) -> (
    _cmd_spawn_pose(profile, 'standing');
);

_cmd_spawn_pose(profile, pose) -> (
    p = player();
    if(!p, return());
    pos = query(p, 'pos');
    prof = if(profile ~ '.*:.*', {'texture' -> profile}, {'name' -> profile});
    e = spawn('mannequin', pos);
    if(!e, e = spawn('minecraft:mannequin', pos));
    if(!e, (
        print(p, '§cНе удалось заспавнить манекена.');
        return();
    ));
    modify(e, 'nbt_merge', {
        'profile' -> prof,
        'Pose' -> pose,
        'pose' -> pose
    });
    put(global_manny_hp, e~'uuid', query(e, 'health'));
    print(p, '§aМанекен заспавнен.');
);

_cmd_egg() -> (
    p = player();
    if(!p, return());
    run('give ' + p~'name' + ' minecraft:egg[minecraft:custom_data={MannequinEgg:1b}] 1');
    print(p, '§aЯйцо призыва выдано.');
);

__on_tick() -> (
    mannequins = entity_selector('@e[type=minecraft:mannequin]');
    if(length(mannequins) == 0, mannequins = entity_selector('@e[type=mannequin]'));
    if(length(mannequins) == 0, return());
    for(mannequins, (
        m = _;
        if(m && !m~'removed', (
            _mannequin_tick(m);
            _update_pose(m);
        ));
    ));
);

_update_pose(e) -> (
    pos = query(e, 'pos');
    in_water = (block(pos) == 'water' || block(pos + [0, 0.5, 0]) == 'water');
    if(in_water, (
        modify(e, 'nbt_merge', {'Pose' -> 'swimming', 'pose' -> 'swimming'});
    ), (
        modify(e, 'nbt_merge', {'Pose' -> 'standing', 'pose' -> 'standing'});
    ));
);

_nearest_player(pos) -> (
    plist = players();
    nearest = null;
    min_d = 999;
    for(plist, (
        p = _;
        if(p && !p~'removed', (
            d = _dist(pos, query(p, 'pos'));
            if(d < min_d, min_d = d; nearest = p);
        ));
    ));
    return(nearest);
);

_mannequin_tick(m) -> (
    uid = m~'uuid';
    mpos = query(m, 'pos');
    hp = query(m, 'health');
    if(!has(global_manny_hp, uid), put(global_manny_hp, uid, hp));
    if(hp < get(global_manny_hp, uid), (
        put(global_manny_hp, uid, hp);
        nearest = _nearest_player(mpos);
        if(nearest, put(global_manny_target, uid, nearest));
    ));
    target = get(global_manny_target, uid);
    if(target && (target~'removed' || query(target, 'health') <= 0), (
        delete(global_manny_target, uid);
        target = null;
    ));
    if(!target, (
        modify(m, 'motion', [0, 0, 0]);
        return();
    ));
    tpos = query(target, 'pos');
    dx = tpos:0 - mpos:0;
    dz = tpos:2 - mpos:2;
    dist = sqrt(dx*dx + dz*dz);
    if(dist < 0.1, return());
    flee = hp <= 8;
    if(flee, (
        vx = -dx / dist * 0.2;
        vz = -dz / dist * 0.2;
        yaw = atan2(-dx, dz) * 180 / PI;
    ), (
        vx = dx / dist * 0.15;
        vz = dz / dist * 0.15;
        yaw = atan2(-dx, dz) * 180 / PI;
    ));
    new_x = mpos:0 + vx;
    new_z = mpos:2 + vz;
    new_y = mpos:1;
    bx = floor(new_x); by = floor(new_y); bz = floor(new_z);
    b1 = block([bx, by, bz]);
    b2 = block([bx, by + 1, bz]);
    free_blocks = ['air', 'cave_air', 'water', 'lava', 'short_grass', 'tall_grass'];
    if((free_blocks ~ b1) && (free_blocks ~ b2), (
        below = block([bx, by - 1, bz]);
        if(below == 'air' || below == 'cave_air', new_y = new_y - 0.4);
        modify(m, 'pos', [new_x, new_y, new_z]);
    ));
    modify(m, 'yaw', yaw);
    modify(m, 'motion', [0, 0, 0]);
    if(!flee && dist < 3, (
        now = tick_time();
        last = get(global_last_attack, uid);
        if(last == null || now - last >= 20, (
            dmg = if(_has_sword(m), 4, 1);
            modify(target, 'health', query(target, 'health') - dmg);
            put(global_last_attack, uid, now);
            particle('damage_indicator', tpos + [0, 1, 0], 3, 0.2, 0.2, 0.2, 0.05);
        ));
    ));
);

_has_sword(m) -> (
    h = query(m, 'holds');
    if(!h, return(false));
    if(type(h) == 'list' && length(h) > 0 && type(h:0) == 'list', (
        for(h, (
            id = _:0;
            if(id ~ '.*sword.*', return(true));
        ));
        return(false);
    ));
    id = h:0;
    return(id ~ '.*sword.*');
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
    _cmd_spawn_pose(query(player, 'name'), 'standing');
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
    put(global_manny_target, entity~'uuid', player);
);
