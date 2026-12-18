__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'command_permission' -> 'ops',
    'commands' -> {
        'spawn <profile>' -> '_cmd_spawn_def',
        'spawn <profile> <pose>' -> '_cmd_spawn',
        'egg' -> '_cmd_egg'
    },
    'arguments' -> {
        'profile' -> {'type' -> 'string'},
        'pose' -> {'type' -> 'string', 'suggest' -> ['standing', 'crouching', 'swimming', 'fall_flying']}
    }
};

global_manny = {};

_cmd_spawn_def(profile) -> (
    _cmd_spawn(profile, 'standing');
);

_cmd_spawn(profile, pose) -> (
    p = player();
    if(!p, return());
    pos = query(p, 'pos');
    prof = if(profile ~ ':', {'texture' -> profile}, {'name' -> profile});
    nbt = {'profile' -> prof, 'pose' -> pose};
    e = spawn('mannequin', pos, nbt);
    if(!e, e = spawn('minecraft:mannequin', pos, nbt));
    if(!e, (
        print(p, '§cНе удалось заспавнить манекена.');
        return();
    ));
    put(global_manny, e~'uuid', {
        'mode' -> 'idle',
        'target' -> null,
        'until' -> 0,
        'last_attack' -> 0,
        'last_hp' -> query(e, 'health')
    });
    print(p, '§aМанекен заспавнен.');
);

_cmd_egg() -> (
    p = player();
    if(!p, return());
    run('give ' + p~'name' + ' minecraft:egg[minecraft:custom_data={MannequinEgg:1b}] 1');
    print(p, '§aЯйцо призыва выдано.');
);

_dist(a, b) -> (
    dx = a:0 - b:0;
    dy = a:1 - b:1;
    dz = a:2 - b:2;
    return(sqrt(dx*dx + dy*dy + dz*dz));
);

_nearest_player(pos) -> (
    plist = entity_selector('@a');
    nearest = null;
    min_d = 999999;
    loop(length(plist), i = _;
        p = plist:i;
        if(p && !p~'removed' && p~'type' == 'player', (
            d = _dist(pos, query(p, 'pos'));
            if(d < min_d, (
                min_d = d;
                nearest = p;
            ));
        ));
    );
    return(nearest);
);

_has_sword(m) -> (
    h = query(m, 'holds');
    if(h, (
        if(type(h) == 'list' && length(h) > 0, (
            if(type(h:0) == 'list', (
                loop(length(h), i = _;
                    id = h:i:0;
                    if(id ~ 'sword', return(true));
                );
            ), (
                if(h:0 ~ 'sword', return(true));
            ));
        ));
    ));
    nbt = query(m, 'nbt');
    if(nbt, (
        eq = get(nbt, 'equipment');
        if(eq, (
            mh = get(eq, 'mainhand');
            if(!mh, mh = get(eq, 'weapon.mainhand'));
            if(mh, (
                id = get(mh, 'id');
                if(id && (id ~ 'sword'), return(true));
            ));
        ));
        hi = get(nbt, 'HandItems');
        if(hi && type(hi) == 'list' && length(hi) > 0, (
            id = get(hi:0, 'id');
            if(id && (id ~ 'sword'), return(true));
        ));
    ));
    return(false);
);

_is_passable(b) -> (
    return((b ~ 'air') || (b ~ 'water') || (b ~ 'grass') || (b ~ 'fern') || (b ~ 'lava'));
);

_trigger_hit(m, attacker) -> (
    if(!m || m~'removed' || !attacker || attacker~'removed', return());
    uid = m~'uuid';
    hp = query(m, 'health');
    if(hp <= 0, return());
    mode = if(hp <= 8, 'flee', 'attack');
    put(global_manny, uid, {
        'mode' -> mode,
        'target' -> attacker~'name',
        'until' -> tick_time() + 200,
        'last_attack' -> 0,
        'last_hp' -> hp
    });
    sound('entity.villager.hurt', query(m, 'pos'), 1.0, 1.0, 'player');
);

_move_manny(m, mpos, dir_x, dir_z, speed) -> (
    nx = mpos:0 + dir_x * speed;
    nz = mpos:2 + dir_z * speed;
    ny = mpos:1;
    fx = floor(nx);
    fy = floor(ny);
    fz = floor(nz);
    b_feet = block([fx, fy, fz]);
    b_head = block([fx, fy + 1, fz]);
    can_move = false;
    if(_is_passable(b_feet) && _is_passable(b_head), (
        can_move = true;
        b_below = block([fx, fy - 1, fz]);
        if(_is_passable(b_below), (
            ny = ny - 0.5;
            b2 = block([fx, floor(ny) - 1, fz]);
            if(!_is_passable(b2), ny = floor(ny));
        ), (
            ny = fy;
        ));
    ), (
        b_up1 = block([fx, fy + 1, fz]);
        b_up2 = block([fx, fy + 2, fz]);
        if(_is_passable(b_up1) && _is_passable(b_up2), (
            can_move = true;
            ny = ny + 1.0;
        ));
    ));
    if(can_move, (
        modify(m, 'pos', [nx, ny, nz]);
    ), (
        nx2 = mpos:0 + (-dir_z) * speed;
        nz2 = mpos:2 + dir_x * speed;
        fx2 = floor(nx2);
        fz2 = floor(nz2);
        if(_is_passable(block([fx2, fy, fz2])) && _is_passable(block([fx2, fy + 1, fz2])), (
            modify(m, 'pos', [nx2, fy, nz2]);
        ));
    ));
);

_update_pose(m, mode) -> (
    if(mode == 'idle', (
        pos = query(m, 'pos');
        in_water = (block(pos) ~ 'water' || block(pos + [0, 0.5, 0]) ~ 'water');
        if(in_water, (
            modify(m, 'nbt_merge', {'pose' -> 'swimming'});
        ), (
            modify(m, 'nbt_merge', {'pose' -> 'standing'});
        ));
    ), (
        modify(m, 'nbt_merge', {'pose' -> 'standing'});
    ));
);

__on_player_attacks_entity(player, entity) -> (
    if(!entity, return());
    typ = entity~'type';
    if(!(typ ~ 'mannequin'), return());
    _trigger_hit(entity, player);
);

__on_tick() -> (
    t = tick_time();
    mannys = entity_selector('@e[type=minecraft:mannequin]');
    if(length(mannys) == 0, mannys = entity_selector('@e[type=mannequin]'));
    if(length(mannys) == 0, return());
    loop(length(mannys), i = _;
        m = mannys:i;
        if(m && !m~'removed', (
            uid = m~'uuid';
            hp = query(m, 'health');
            if(hp <= 0, (
                delete(global_manny, uid);
            ), (
                if(!has(global_manny, uid), (
                    put(global_manny, uid, {
                        'mode' -> 'idle',
                        'target' -> null,
                        'until' -> 0,
                        'last_attack' -> 0,
                        'last_hp' -> hp
                    });
                ));
                state = get(global_manny, uid);
                last_hp = get(state, 'last_hp');
                if(hp < last_hp - 0.1 && get(state, 'mode') != 'flee', (
                    mpos = query(m, 'pos');
                    np = _nearest_player(mpos);
                    if(np, _trigger_hit(m, np));
                ));
                put(state, 'last_hp', hp);
                mode = get(state, 'mode');
                if(mode == 'idle' || t > get(state, 'until'), (
                    put(state, 'mode', 'idle');
                    _update_pose(m, 'idle');
                    modify(m, 'motion', [0, 0, 0]);
                ), (
                    target_p = player(get(state, 'target'));
                    if(!target_p || target_p~'removed' || query(target_p, 'health') <= 0, (
                        put(state, 'mode', 'idle');
                        _update_pose(m, 'idle');
                    ), (
                        mpos = query(m, 'pos');
                        tpos = query(target_p, 'pos');
                        dx = tpos:0 - mpos:0;
                        dz = tpos:2 - mpos:2;
                        dist = sqrt(dx*dx + dz*dz);
                        if(dist < 0.05, (
                            dx = 0.1; dz = 0; dist = 0.1;
                        ));
                        if(mode == 'flee', (
                            dir_x = -dx / dist;
                            dir_z = -dz / dist;
                            _move_manny(m, mpos, dir_x, dir_z, 0.22);
                            yaw = atan2(-dir_x, dir_z) * 180 / PI;
                            modify(m, 'yaw', yaw);
                            _update_pose(m, 'flee');
                            if(dist > 25, (
                                put(state, 'mode', 'idle');
                            ));
                        ), (
                            if(dist > 2.2, (
                                dir_x = dx / dist;
                                dir_z = dz / dist;
                                _move_manny(m, mpos, dir_x, dir_z, 0.18);
                                yaw = atan2(-dir_x, dir_z) * 180 / PI;
                                modify(m, 'yaw', yaw);
                            ), (
                                yaw = atan2(-dx, dz) * 180 / PI;
                                modify(m, 'yaw', yaw);
                                last_atk = get(state, 'last_attack');
                                if(t - last_atk >= 20, (
                                    sword = _has_sword(m);
                                    dmg = if(sword, 5, 2);
                                    tname = target_p~'name';
                                    run('damage ' + tname + ' ' + dmg + ' minecraft:mob_attack');
                                    sound(if(sword, 'entity.player.attack.strong', 'entity.player.attack.weak'), tpos, 1.0, 1.0, 'player');
                                    particle(if(sword, 'crit', 'damage_indicator'), tpos + [0, 1, 0], 5, 0.2, 0.2, 0.2, 0.05);
                                    put(state, 'last_attack', t);
                                ));
                            ));
                            _update_pose(m, 'attack');
                        ));
                    ));
                ));
            ));
        ));
    ));
);

_is_mannequin_egg(item_tuple) -> (
    if(!item_tuple || item_tuple:0 != 'minecraft:egg' && item_tuple:0 != 'egg', return(false));
    nbt = item_tuple:2;
    if(!nbt, return(false));
    custom = get(nbt, 'custom_data');
    if(!custom, custom = get(nbt, 'minecraft:custom_data'));
    if(custom && get(custom, 'MannequinEgg') == 1, return(true));
    comp = get(nbt, 'components');
    if(comp, (
        custom = get(comp, 'minecraft:custom_data');
        if(!custom, custom = get(comp, 'custom_data'));
        if(custom && get(custom, 'MannequinEgg') == 1, return(true));
    ));
    return(false);
);

__on_player_uses_item(player, item_tuple, hand) -> (
    if(!_is_mannequin_egg(item_tuple), return());
    _cmd_spawn_def(query(player, 'name'));
    slot = query(player, 'selected_slot');
    cnt = item_tuple:1;
    if(cnt > 1, (
        inventory_set(player, slot, cnt - 1, 'minecraft:egg', item_tuple:2);
    ), (
        inventory_set(player, slot, 0);
    ));
    return('cancel');
);
