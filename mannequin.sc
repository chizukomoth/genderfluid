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
    print(p, '§aМанекен заспавнен.');
);

_cmd_egg() -> (
    p = player();
    if(!p, return());
    run('give ' + p~'name' + ' minecraft:egg[minecraft:custom_data={MannequinEgg:1b}] 1');
    print(p, '§aЯйцо призыва выдано.');
);

__on_entity_damaged(entity, source, amount, cause) -> (
    if(!entity, return());
    typ = entity~'type';
    if(!(typ ~ 'mannequin'), return());
    if(source && !source~'removed', (
        put(global_manny_target, entity~'uuid', source);
    ));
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

_mannequin_tick(m) -> (
    uid = m~'uuid';
    mpos = query(m, 'pos');
    target = get(global_manny_target, uid);
    if(target && (target~'removed' || query(target, 'health') <= 0), (
        delete(global_manny_target, uid);
        target = null;
    ));
    if(!target, return());
    tpos = query(target, 'pos');
    dx = tpos:0 - mpos:0;
    dy = tpos:1 - mpos:1;
    dz = tpos:2 - mpos:2;
    dist = sqrt(dx*dx + dy*dy + dz*dz);
    if(dist < 0.1, return());
    hp = query(m, 'health');
    if(hp <= 10, (
        vx = -dx / dist * 0.3;
        vz = -dz / dist * 0.3;
        modify(m, 'motion', [vx, 0.1, vz]);
        yaw = atan2(-dx, dz) * 180 / PI;
        modify(m, 'yaw', yaw);
    ), (
        vx = dx / dist * 0.2;
        vz = dz / dist * 0.2;
        modify(m, 'motion', [vx, 0.1, vz]);
        yaw = atan2(-dx, dz) * 180 / PI;
        modify(m, 'yaw', yaw);
        if(dist < 3, (
            now = tick_time();
            last = get(global_last_attack, uid);
            if(last == null || now - last >= 20, (
                dmg = _weapon_damage(m);
                modify(target, 'health', query(target, 'health') - dmg);
                put(global_last_attack, uid, now);
                particle('damage_indicator', tpos + [0, 1, 0], 3, 0.2, 0.2, 0.2, 0.05);
            ));
        ));
    ));
);

_weapon_damage(m) -> (
    holds = query(m, 'holds');
    if(holds && holds:0 ~ '.*sword.*', return(4));
    return(1);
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
