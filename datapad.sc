__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

// 'sga' — руны через шрифт minecraft:alt
// 'ru'  — обычный читаемый текст
global_pad_mode = 'sga';
global_pad_cooldown = {};

_pad_has_data(it) -> (
    if(!it || !it:2, return(false));
    d = it:2;
    if(d:'components', d = d:'components');
    if(!d, return(false));
    if(d:'minecraft:custom_data', d = d:'minecraft:custom_data');
    if(!d, return(false));
    if(d:'custom_data', d = d:'custom_data');
    if(!d, return(false));
    return(d:'alien_pad' == 1);
);

_pad_tellraw(p, prefix, pcol, text, tcol, is_sga) -> (
    if(!p || p~'removed', return());
    font_part = '';
    if(is_sga, font_part = ',"font":"minecraft:alt"');
    extra = '{"text":"' + text + '","color":"' + tcol + '"' + font_part + '}';
    cmd = '{"text":"' + prefix + '","color":"' + pcol + '","extra":[' + extra + ']}';
    run('tellraw ' + p~'name' + ' ' + cmd);
);

_pad_system(p, text, col) -> (
    _pad_tellraw(p, '[СИСТЕМА] ', '#AA00AA', text, col, false);
);

_pad_line(p, sga, ru) -> (
    if(global_pad_mode == 'sga', (
        _pad_tellraw(p, '> ', '#555555', sga, '#AA00AA', true);
        return();
    ));
    _pad_tellraw(p, '> ', '#555555', ru, '#AA00AA', false);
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

    _pad_line(p,
        "the target is very good at hiding, but...",
        "Цель очень хорошо умеет прятаться, но..."
    );

    particle('sculk_soul', pos(p), 10, 0.5, 1.0, 0.5, 0.05);
    modify(p, 'effect', 'nausea', 80, 0, false, false);

    schedule(40, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.note_block.bit', pos(p), 1.0, 0.7, 'player');
            _pad_line(p,
                "she won't get away with it. our bodies are far too...",
                "Ей это с рук не сойдет. Наши тела слишком уж..."
            );
            particle('sculk_charge_pop', pos(p), 5, 0.5, 0.5, 0.5, 0);
        ))
    ));

    schedule(80, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.note_block.bit', pos(p), 1.0, 0.9, 'player');
            _pad_line(p,
                "ill-suited for the environment on this island...",
                "...плохо приспособлены к условиям на этом острове..."
            );
        ))
    ));

    schedule(120, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.amethyst_block.resonate', pos(p), 1.0, 0.5, 'player');
            _pad_line(p,
                "unlike hers. if we don't manage to...",
                "...в отличие от её. Если мы не успеем..."
            );
            _pad_line(p,
                "catch her within an hour and a half...",
                "...поймать её за полтора часа..."
            );
            _pad_system(p, 'ОШИБКА. СВЯЗЬ ПРЕРВАНА.', '#FF5555');
            particle('sculk_soul', pos(p), 20, 0.5, 0.5, 0.5, 0.1);
        ))
    ));

    return('cancel')
);
