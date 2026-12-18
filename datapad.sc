__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

// 'sga' — шрифт minecraft:alt (руны зачарования)
// 'ru'  — обычный читаемый русский
global_pad_mode = 'sga';
global_pad_cooldown = {};

_pad_has_data(it) -> (
    if(!it || !it:2, return(false));
    cd = null;
    if(has(it:2, 'components'), (
        comps = it:2:'components';
        if(type(comps) == 'map' && has(comps, 'minecraft:custom_data'),
            cd = comps:'minecraft:custom_data'
        );
    ));
    if(!cd && has(it:2, 'minecraft:custom_data'), cd = it:2:'minecraft:custom_data');
    if(!cd && has(it:2, 'custom_data'), cd = it:2:'custom_data');
    if(!cd && has(it:2, 'tag'), cd = it:2:'tag');
    if(!cd, cd = it:2);
    if(type(cd) != 'map', return(false));
    if(!has(cd, 'alien_pad'), return(false));
    val = cd:'alien_pad';
    return(val == 1 || val == true);
);

_pad_esc(s) -> (
    s = replace(s, '\\', '\\\\');
    s = replace(s, '"', '\\"');
    s = replace(s, '\'', '\\u0027');
    return(s);
);

_pad_tellraw(p, prefix, pcol, text, tcol, is_sga) -> (
    if(!p || p~'removed', return());
    font_part = if(is_sga, ',"font":"minecraft:alt"', '');
    extra = '{"text":"' + _pad_esc(text) + '","color":"' + tcol + '"' + font_part + '}';
    js = '{"text":"' + _pad_esc(prefix) + '","color":"' + pcol + '","extra":[' + extra + ']}';
    // Оборачиваем JSON в одинарные кавычки, чтобы пробелы не ломали tellraw
    run('tellraw ' + p~'name' + ' \'' + js + '\'');
);

_pad_system(p, text, col) -> (
    _pad_tellraw(p, '[СИСТЕМА] ', '#AA00AA', text, col, false);
);

_pad_line(p, sga, ru) -> (
    if(global_pad_mode == 'sga',
        _pad_tellraw(p, '> ', '#555555', sga, '#AA00AA', true),
        _pad_tellraw(p, '> ', '#555555', ru, '#AA00AA', false)
    )
);

__on_player_uses_item(p, it, h) -> (
    if(!_pad_has_data(it), return());

    p_name = p~'name';
    t = tick_time();

    if(has(global_pad_cooldown, p_name) && t < global_pad_cooldown:p_name, (
        display_title(p, 'actionbar', format('#FF5555 СИСТЕМА ЗАБЛОКИРОВАНА'), 0, 30, 5);
        return('cancel');
    ));
    global_pad_cooldown:p_name = t + 140;

    sound('block.respawn_anchor.deplete', pos(p), 1.0, 0.5, 'player');
    sound('block.note_block.bit', pos(p), 1.0, 0.5, 'player');

    _pad_system(p, 'Доступ к поврежденному сектору памяти...', '#AAAAAA');

    // Для minecraft:alt только строчные a-z
    _pad_line(p,
        'the target is very good at hiding, but...',
        'Цель очень хорошо умеет прятаться, но...'
    );

    particle('sculk_soul', pos(p), 10, 0.5, 1.0, 0.5, 0.05);
    modify(p, 'effect', 'nausea', 80, 0, false, false);

    schedule(40, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.note_block.bit', pos(p), 1.0, 0.7, 'player');
            _pad_line(p,
                'she wont get away with it. our bodies are far too...',
                'Ей это с рук не сойдет. Наши тела слишком уж...'
            );
            particle('sculk_charge_pop', pos(p), 5, 0.5, 0.5, 0.5, 0);
        ))
    ));

    schedule(80, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.note_block.bit', pos(p), 1.0, 0.9, 'player');
            _pad_line(p,
                'ill-suited for the environment on this island...',
                '...плохо приспособлены к условиям на этом острове...'
            );
        ))
    ));

    schedule(120, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.amethyst_block.resonate', pos(p), 1.0, 0.5, 'player');
            _pad_line(p,
                'unlike hers. if we dont manage to...',
                '...в отличие от её. Если мы не успеем...'
            );
            _pad_line(p,
                'catch her within an hour and a half...',
                '...поймать её за полтора часа...'
            );
            _pad_system(p, 'ОШИБКА. СВЯЗЬ ПРЕРВАНА.', '#FF5555');
            particle('sculk_soul', pos(p), 20, 0.5, 0.5, 0.5, 0.1);
        ))
    ));

    return('cancel')
);
