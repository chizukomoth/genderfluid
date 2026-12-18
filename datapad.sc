__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

// 'sga' — настоящий SGA-шрифт (minecraft:alt)
// 'ru'  — обычный читаемый русский
// 'en'  — обычный читаемый английский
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

_pad_send(p, comp) -> (
    if(!p || p~'removed', return());
    // Экранируем JSON для передачи в аргумент команды tellraw
    js = replace(encode_json(comp), '"', '\\"');
    run('tellraw ' + p~'name' + ' ' + js);
);

_pad_system(p, text, color) -> (
    _pad_send(p, {
        'text': '[СИСТЕМА] ',
        'color': '#AA00AA',
        'extra': [
            {
                'text': text,
                'color': color
            }
        ]
    });
);

_pad_line(p, sga_en, ru, en) -> (
    if(global_pad_mode == 'sga',
        _pad_send(p, {
            'text': '> ',
            'color': '#555555',
            'extra': [
                {
                    'text': sga_en,
                    'color': '#AA00AA',
                    'font': 'minecraft:alt'
                }
            ]
        })
    ,
        _pad_send(p, {
            'text': '> ',
            'color': '#555555',
            'extra': [
                {
                    'text': if(global_pad_mode == 'en', en, ru),
                    'color': '#AA00AA'
                }
            ]
        })
    )
);

__on_player_uses_item(p, it, h) -> (
    if(!_pad_has_data(it), return());

    p_name = p~'name';
    t = tick_time();

    if(has(global_pad_cooldown, p_name) && t < global_pad_cooldown:p_name,
        display_title(p, 'actionbar', format('#FF5555 СИСТЕМА ЗАБЛОКИРОВАНА'), 0, 30, 5);
        return('cancel')
    );
    global_pad_cooldown:p_name = t + 140; // 7 сек, чтобы не перекрывало 6-сек сцену

    sound('block.respawn_anchor.deplete', pos(p), 1.0, 0.5, 'player');
    sound('block.note_block.bit', pos(p), 1.0, 0.5, 'player');

    _pad_system(p, 'Доступ к поврежденному сектору памяти...', '#AAAAAA');

    // ВАЖНО: для minecraft:alt текст должен быть в нижнем регистре a-z
    _pad_line(p,
        'the target is very good at hiding, but...',
        'Цель очень хорошо умеет прятаться, но...',
        'The target is very good at hiding, but...'
    );

    particle('sculk_soul', pos(p), 10, 0.5, 1.0, 0.5, 0.05);
    modify(p, 'effect', 'nausea', 80, 0, false, false);

    // Часть 1 (через 2 секунды)
    schedule(40, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.note_block.bit', pos(p), 1.0, 0.7, 'player');
            _pad_line(p,
                'she won\'t get away with it. our bodies are far too...',
                'Ей это с рук не сойдёт. Наши тела слишком уж...',
                'She won\'t get away with it. Our bodies are far too...'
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
                '...плохо приспособлены к условиям на этом острове...',
                '...ill-suited for the environment on this island...'
            );
        ))
    ));

    // Часть 3 (через 6 секунд)
    schedule(120, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.amethyst_block.resonate', pos(p), 1.0, 0.5, 'player');
            _pad_line(p,
                'unlike hers. if we don\'t manage to...',
                '...в отличие от её. Если мы не успеем...',
                '...unlike hers. If we don\'t manage to...'
            );
            _pad_line(p,
                'catch her within an hour and a half...',
                '...поймать её за полтора часа...',
                '...catch her within an hour and a half...'
            );
            _pad_system(p, 'ОШИБКА. СВЯЗЬ ПРЕРВАНА.', '#FF5555');
            particle('sculk_soul', pos(p), 20, 0.5, 0.5, 0.5, 0.1);
        ))
    ));

    return('cancel')
);
