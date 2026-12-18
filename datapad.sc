__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

// 'sga' — шрифт minecraft:alt (руны стола зачарования)
// 'ru'  — обычный читаемый русский текст
global_pad_mode = 'sga';
global_pad_cooldown = {};

_esc(s) -> (
    s = replace(s, '\\', '\\\\');
    s = replace(s, '"', '\\"');
    return(s);
);

_pad_tellraw(p, prefix, pcol, text, tcol, is_sga) -> (
    if(!p || p~'removed', return());
    font = if(is_sga, ',"font":"minecraft:alt"', '');
    extra = '{"text":"' + _esc(text) + '","color":"' + tcol + '"' + font + '}';
    js = '{"text":"' + _esc(prefix) + '","color":"' + pcol + '","extra":[' + extra + ']}';
    // В Brigadier JSON с пробелами обязан быть в кавычках:
    run('tellraw ' + p~'name' + ' \'' + js + '\'');
);

_pad_system(p, text, col) -> (
    _pad_tellraw(p, '[СИСТЕМА] ', '#AA00AA', text, col, false);
);

_pad_line(p, sga_en, ru) -> (
    if(global_pad_mode == 'sga',
        _pad_tellraw(p, '> ', '#555555', sga_en, '#AA00AA', true),
        _pad_tellraw(p, '> ', '#555555', ru, '#AA00AA', false)
    )
);

__on_player_uses_item(p, it, h) -> (
    if(!it || !it:2, return());
    cd = it:2:'components':'minecraft:custom_data';
    if(!cd || cd:'alien_pad' != 1, return());

    p_name = p~'name';
    t = tick_time();

    if(has(global_pad_cooldown, p_name) && t < global_pad_cooldown:p_name,
        display_title(p, 'actionbar', format('#FF5555 СИСТЕМА ЗАБЛОКИРОВАНА'), 0, 30, 5);
        return('cancel')
    );
    global_pad_cooldown:p_name = t + 120;

    sound('block.respawn_anchor.deplete', pos(p), 1.0, 0.5, 'player');
    sound('block.note_block.bit', pos(p), 1.0, 0.5, 'player');

    _pad_system(p, 'Доступ к поврежденному сектору памяти...', '#AAAAAA');

    // Для шрифта minecraft:alt нужны только строчные a-z
    _pad_line(p,
        'the target is very good at hiding, but...',
        'Цель очень хорошо умеет прятаться, но...'
    );

    particle('sculk_soul', pos(p), 10, 0.5, 1.0, 0.5, 0.05);
    modify(p, 'effect', 'nausea', 80, 0, false, false);

    // Часть 1 (через 2 секунды)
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

    // Часть 2 (через 4 секунды)
    schedule(80, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.note_block.bit', pos(p), 1.0, 0.9, 'player');
            _pad_line(p,
                'ill-suited for the environment on this island...',
                '...плохо приспособлены к условиям на этом острове...'
            );
        ))
    ));

    // Часть 3 (через 6 секунд)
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
