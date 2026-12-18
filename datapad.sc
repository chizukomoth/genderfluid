__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

// 'sga' — шрифт SGA (minecraft:alt)
// 'ru'  — обычный читаемый русский
global_pad_mode = 'sga';

global_pad_cooldown = {};

_pad_has_data(it) -> (
    if(!it || !it:2, return(false));
    data = it:2;
    cd = null;
    if(data:'components', cd = data:'components':'minecraft:custom_data');
    if(!cd && data:'minecraft:custom_data', cd = data:'minecraft:custom_data');
    if(!cd && data:'custom_data', cd = data:'custom_data');
    if(!cd, cd = data);
    if(!cd, return(false));
    return(cd:'alien_pad' == 1);
);

_json_str(s) -> (
    s = replace(s, '\\', '\\\\');
    s = replace(s, '"', '\\"');
    return('"' + s + '"');
);

_pad_send(p, prefix, prefix_color, text, text_color, font) -> (
    if(!p || p~'removed', return());
    json = '{"text":' + _json_str(prefix) + ',"color":' + _json_str(prefix_color) + ',"extra":[{"text":' + _json_str(text) + ',"color":' + _json_str(text_color);
    if(font != null,
        json = json + ',"font":' + _json_str(font)
    );
    json = json + '}]}';
    run('tellraw ' + p~'name' + ' ' + json);
);

_pad_system(p, text, color) -> (
    _pad_send(p, '[СИСТЕМА] ', '#AA00AA', text, color, null);
);

_pad_line(p, sga_en, ru) -> (
    if(global_pad_mode == 'sga',
        _pad_send(p, '> ', '#555555', sga_en, '#AA00AA', 'minecraft:alt')
    ,
        _pad_send(p, '> ', '#555555', ru, '#AA00AA', null)
    );
);

__on_player_uses_item(p, it, h) -> (
    if(!_pad_has_data(it), return());

    p_name = p~'name';
    t = tick_time();

    if(has(global_pad_cooldown, p_name) && t < global_pad_cooldown:p_name,
        display_title(p, 'actionbar', format('#FF5555 СИСТЕМА ЗАБЛОКИРОВАНА'), 0, 30, 5);
        return('cancel')
    );
    global_pad_cooldown:p_name = t + 140;

    sound('block.respawn_anchor.deplete', pos(p), 1.0, 0.5, 'player');
    sound('block.note_block.bit', pos(p), 1.0, 0.5, 'player');

    _pad_system(p, 'Доступ к поврежденному сектору памяти...', '#AAAAAA');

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
                'she won\'t get away with it. our bodies are far too...',
                'Ей это с рук не сойдёт. Наши тела слишком уж...'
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
                'unlike hers. if we don\'t manage to...',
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
