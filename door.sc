__config() -> {
    'scope' -> 'global',
    'commands' -> {
        'door add <id> <from> <to>' -> 'door_add',
        'door remove <id>' -> 'door_remove',
        'door link <id>' -> 'door_link',
        'assign keycard <id>' -> 'assign_keycard'
    },
    'arguments' -> {
        'id' -> {'type' -> 'term'},
        'from' -> {'type' -> 'pos'},
        'to' -> {'type' -> 'pos'}
    }
};

load_doors() -> (
    d = read_file('doors', 'json');
    if(d == null, {}, d)
);

save_doors(d) -> write_file('doors', 'json', d);

door_add(id, from, to) -> (
    doors = load_doors();
    doors = put(doors, id, {'from' -> from, 'to' -> to});
    save_doors(doors);
    print(player(), str('Дверь %s добавлена', id));
);

door_remove(id) -> (
    doors = load_doors();
    if(!has(doors, id), return(print(player(), str('Дверь %s не найдена', id))));
    delete(doors, id);
    save_doors(doors);
    print(player(), str('Дверь %s удалена', id));
);

door_link(id) -> (
    doors = load_doors();
    if(!has(doors, id), return(print(player(), str('Дверь %s не найдена', id))));
    hit = query(player(), 'trace', 10, 'blocks');
    if(hit == null, return(print(player(), 'Смотрите на блок (кнопку или наблюдатель)')));
    doors = put(doors, id, put(get(doors, id), 'link', pos(hit)));
    save_doors(doors);
    print(player(), str('Дверь %s привязана к блоку', id));
);

assign_keycard(id) -> (
    slot = player():'selected_slot';
    stack = inventory_get(player(), slot);
    if(stack == null || stack:1 == 0, return(print(player(), 'Возьмите предмет в руку')));
    inventory_set(player(), slot, stack:1, stack:0, {'components' -> {'minecraft:custom_data' -> {'keycard' -> id}}});
    print(player(), str('Предмет теперь ключ-карта %s', id));
);

keycard_of(item) -> (
    nbt = item:2;
    if(nbt == null, null, get(nbt, 'components', 'minecraft:custom_data', 'keycard'))
);

can_open(card, door_id) -> (
    card == door_id || (card == 'ENTRANCE' && length(replace(door_id, 'ENTRANCE', '')) < length(door_id))
);

open_door(d) -> (
    a = d:'from';
    b = d:'to';
    lo = [min(a:0, b:0), min(a:1, b:1), min(a:2, b:2)];
    hi = [max(a:0, b:0), max(a:1, b:1), max(a:2, b:2)];
    volume(lo, hi, set(_x, _y, _z, 'air'));
    cx = floor((lo:0 + hi:0) / 2);
    cy = floor((lo:1 + hi:1) / 2);
    cz = floor((lo:2 + hi:2) / 2);
    run(str('execute positioned %d %d %d run playsound compsystem:server_ambient ambient @a ~ ~ ~ 1 0.8 0.1', cx, cy, cz));
    run(str('execute positioned %d %d %d run playsound minecraft:block.piston.extend ambient @a ~ ~ ~ 1 0.5 0.1', cx, cy, cz));
    run(str('execute positioned %d %d %d run shake at ~ ~ ~ 10 0.5 60 1', cx, cy, cz));
);

__on_player_right_clicks_block(player, item_tuple, hand, block, face, hitvec) -> (
    if(hand != 'mainhand', return());
    card = keycard_of(item_tuple);
    if(card == null, return());
    doors = load_doors();
    bp = pos(block);
    for(keys(doors),
        d = get(doors, _);
        if(d:'link' == bp && can_open(card, _), open_door(d))
    );
);