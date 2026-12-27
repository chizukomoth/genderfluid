__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'command_permission' -> 'ops',
    'commands' -> {
        'pos_a' -> _() -> select_look('pos_a'),
        'pos_b' -> _() -> select_look('pos_b'),
        'pos_a <pos>' -> ['select_point', 'pos_a'],
        'pos_b <pos>' -> ['select_point', 'pos_b'],
        'create <id>' -> 'cmd_create',
        'link <id>' -> 'cmd_link_look',
        'link <id> <pos>' -> 'cmd_link',
        'unlink <id>' -> 'cmd_unlink',
        'tag <id> <tag>' -> 'cmd_tag',
        'untag <id> <tag>' -> 'cmd_untag',
        'assign <key>' -> 'cmd_assign',
        'clear' -> 'cmd_clear',
        'close <id>' -> 'cmd_close',
        'close_tag <tag>' -> 'cmd_close_tag',
        'remove <id>' -> 'cmd_remove',
        'list' -> 'cmd_list'
    },
    'arguments' -> {
        'id' -> {'type' -> 'term', 'suggester' -> _(args) -> keys(global_doors)},
        'tag' -> {'type' -> 'term', 'suggester' -> _(args) -> all_tags()},
        'key' -> {'type' -> 'term', 'suggester' -> _(args) -> [...keys(global_doors), ...all_tags()]}
    }
};

global_doors = {};
global_selection = {};
global_max_volume = 4096;
global_card_path = 'components."minecraft:custom_data".keycard_ids';
global_old_path = 'components."minecraft:custom_data".keycard_id';

__on_start() -> (
    data = read_file('doors', 'json');
    if(data, global_doors = data)
);

save_doors() -> write_file('doors', 'json', global_doors);

error_msg(text) -> print(format('r ' + text));
ok_msg(text) -> print(format('l ' + text));

door_tags(id) -> global_doors:id:'tags' || [];

all_tags() -> (
    tags = [];
    for(keys(global_doors),
        for(door_tags(_), if((tags ~ _) == null, tags += _))
    );
    tags
);

looked_block() -> (
    target = query(player(), 'trace', 6, 'blocks');
    if(target, pos(target), null)
);

select_look(key) -> (
    target = looked_block();
    if(target == null,
        error_msg('Смотри на блок или укажи координаты'),
        select_point(target, key)
    )
);

select_point(point, key) -> (
    p = player();
    name = str(p);
    dim = p ~ 'dimension';
    if(!has(global_selection, name) || global_selection:name:'dim' != dim,
        global_selection:name = {'dim' -> dim}
    );
    global_selection:name:key = point;
    ok_msg(str('%s: %d %d %d', key, ...point))
);

cmd_create(id) -> (
    sel = global_selection:str(player());
    if(!sel || !has(sel, 'pos_a') || !has(sel, 'pos_b'),
        return(error_msg('Сначала выбери pos_a и pos_b'))
    );
    if(has(global_doors, id), return(error_msg('Дверь с таким ID уже есть')));
    if((all_tags() ~ id) != null, return(error_msg('Это имя уже занято тегом')));
    a = sel:'pos_a';
    b = sel:'pos_b';
    size = (abs(a:0 - b:0) + 1) * (abs(a:1 - b:1) + 1) * (abs(a:2 - b:2) + 1);
    if(size > global_max_volume,
        return(error_msg(str('Слишком большая область: %d блоков', size)))
    );
    global_doors:id = {
        'dim' -> sel:'dim',
        'pos_a' -> a,
        'pos_b' -> b,
        'readers' -> [],
        'tags' -> [],
        'open' -> false,
        'blocks' -> []
    };
    save_doors();
    ok_msg(str('Дверь %s создана', id))
);

cmd_link_look(id) -> (
    target = looked_block();
    if(target == null,
        error_msg('Смотри на наблюдатель или укажи координаты'),
        cmd_link(id, target)
    )
);

cmd_link(id, point) -> (
    if(!has(global_doors, id), return(error_msg('Нет такой двери')));
    if(player() ~ 'dimension' != global_doors:id:'dim',
        return(error_msg('Дверь находится в другом измерении'))
    );
    if(block(point) != 'observer', return(error_msg('В этой точке нет наблюдателя')));
    readers = global_doors:id:'readers';
    if((readers ~ point) != null, return(error_msg('Этот наблюдатель уже подключен')));
    global_doors:id:'readers' = [...readers, point];
    save_doors();
    ok_msg(str('Наблюдатель подключен к %s', id))
);

cmd_unlink(id) -> (
    if(!has(global_doors, id), return(error_msg('Нет такой двери')));
    global_doors:id:'readers' = [];
    save_doors();
    ok_msg(str('Все наблюдатели отключены от %s', id))
);

cmd_tag(id, tag) -> (
    if(!has(global_doors, id), return(error_msg('Нет такой двери')));
    if(has(global_doors, tag), return(error_msg('Тег не должен совпадать с ID двери')));
    tags = door_tags(id);
    if((tags ~ tag) != null, return(error_msg('У двери уже есть этот тег')));
    global_doors:id:'tags' = [...tags, tag];
    save_doors();
    ok_msg(str('Тег %s добавлен двери %s', tag, id))
);

cmd_untag(id, tag) -> (
    if(!has(global_doors, id), return(error_msg('Нет такой двери')));
    global_doors:id:'tags' = filter(door_tags(id), _ != tag);
    save_doors();
    ok_msg(str('Тег %s убран с двери %s', tag, id))
);

// ID и теги на карте хранятся строкой через запятую
card_ids(nbt) -> (
    ids = [];
    if(!nbt, return(ids));
    for([get(nbt, global_card_path), get(nbt, global_old_path)],
        if(_ != null,
            clean = replace(str(_), '[^0-9A-Za-z_,.+-]', '');
            for(split(',', clean),
                if(_ != '' && (ids ~ _) == null, ids += _)
            )
        )
    );
    ids
);

cmd_assign(key) -> (
    p = player();
    slot = p ~ 'selected_slot';
    item = inventory_get(p, slot);
    if(!item, return(error_msg('Возьми предмет в основную руку')));
    nbt = item:2;
    if(!nbt, nbt = nbt(str('{id:"minecraft:%s",count:%d}', item:0, item:1)));
    ids = card_ids(nbt);
    if((ids ~ key) == null, ids += key);
    put(nbt, global_card_path, '"' + join(',', ids) + '"');
    delete(nbt, global_old_path);
    inventory_set(p, slot, item:1, item:0, nbt);
    ok_msg(str('%s добавлен. На карте: %s', key, join(', ', ids)))
);

cmd_clear() -> (
    p = player();
    slot = p ~ 'selected_slot';
    item = inventory_get(p, slot);
    if(!item, return(error_msg('Возьми предмет в основную руку')));
    nbt = item:2;
    if(nbt,
        delete(nbt, global_card_path);
        delete(nbt, global_old_path);
        inventory_set(p, slot, item:1, item:0, nbt)
    );
    ok_msg('Все ID и теги с карты удалены')
);

card_fits(ids, id) -> (
    if((ids ~ id) != null, return(true));
    if(first(door_tags(id), (ids ~ _) != null) != null, return(true));
    (ids ~ 'ENTRANCE') != null && (id ~ 'ENTRANCE') != null
);

open_door(id) -> (
    door = global_doors:id;
    a = door:'pos_a';
    b = door:'pos_b';
    saved = [];
    volume(a, b,
        if(!air(_),
            data = block_data(_);
            saved += [pos(_), str(_), block_state(_), if(data, str(data), null)]
        )
    );
    global_doors:id:'blocks' = saved;
    global_doors:id:'open' = true;
    save_doors();
    without_updates(
        volume(a, b, set(_, 'air'))
    );
    x = floor((a:0 + b:0) / 2);
    y = floor((a:1 + b:1) / 2);
    z = floor((a:2 + b:2) / 2);
    at = str('execute in %s positioned %d %d %d run ', door:'dim', x, y, z);
    run(at + 'playsound compsystem:server_ambient ambient @a ~ ~ ~ 1 0.8 0.1');
    run(at + 'playsound minecraft:block.piston.extend ambient @a ~ ~ ~ 1 0.5 0.1');
    run(at + 'shake at ~ ~ ~ 10 0.5 60 1')
);

close_door(id) -> (
    door = global_doors:id;
    in_dimension(door:'dim',
        without_updates(
            for(door:'blocks',
                [point, name, state, data] = _;
                if(data,
                    set(point, name, state, data),
                    set(point, name, state)
                )
            )
        )
    );
    global_doors:id:'open' = false;
    global_doors:id:'blocks' = [];
    save_doors()
);

cmd_close(id) -> (
    if(!has(global_doors, id), return(error_msg('Нет такой двери')));
    if(!global_doors:id:'open', return(error_msg('Дверь уже закрыта')));
    close_door(id);
    ok_msg(str('Дверь %s закрыта', id))
);

cmd_close_tag(tag) -> (
    found = filter(keys(global_doors),
        (door_tags(_) ~ tag) != null && global_doors:_:'open'
    );
    for(found, close_door(_));
    ok_msg(str('Закрыто дверей: %d', length(found)))
);

cmd_remove(id) -> (
    if(!has(global_doors, id), return(error_msg('Нет такой двери')));
    if(global_doors:id:'open', return(error_msg('Сначала закрой дверь')));
    delete(global_doors, id);
    save_doors();
    ok_msg(str('Дверь %s удалена', id))
);

cmd_list() -> (
    if(!global_doors, return(print('Дверей пока нет')));
    for(keys(global_doors),
        door = global_doors:_;
        print(str('%s | теги: %s | наблюдателей: %d | %s',
            _,
            join(', ', door_tags(_)),
            length(door:'readers'),
            if(door:'open', 'открыта', 'закрыта')
        ))
    )
);

__on_player_right_clicks_block(player, item_tuple, hand, block, face, hitvec) -> (
    if(hand != 'mainhand' || block != 'observer', return());
    point = pos(block);
    dim = player ~ 'dimension';
    linked = filter(keys(global_doors),
        global_doors:_:'dim' == dim && (global_doors:_:'readers' ~ point) != null
    );
    if(!linked, return());
    if(!item_tuple, return());
    ids = card_ids(item_tuple:2);
    if(!ids, return());
    matched = filter(linked, card_fits(ids, _));
    if(!matched,
        display_title(player, 'actionbar', format('r Доступ запрещён'));
        return('cancel')
    );
    for(matched,
        if(!global_doors:_:'open', open_door(_))
    );
    display_title(player, 'actionbar', format('l Доступ разрешён'));
    'cancel'
);
