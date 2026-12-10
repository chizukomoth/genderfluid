__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

global_confirm = {};
global_allowed_bots = {};

__on_player_command(p, cmd) -> (
    if(p~'gamemode_id' != 1, return());
    if(p~'permission_level' < 2, return());

    parts = split('\\s+', cmd);
    if(length(parts) < 3 || lower(parts:0) != 'player', return());

    bot_name = parts:1;
    action   = lower(parts:2);
    if(action != 'spawn' && action != 'shadow', return());

    in_idx = map(parts, lower(_)) ~ 'in';
    if(in_idx != null && in_idx + 1 < length(parts),
        gm = lower(parts:(in_idx + 1));
        if(gm != 'creative', return());
    );

    n   = p~'name';
    t   = tick_time();
    key = n + ':' + lower(bot_name);

    // Если это повторный ввод (подтверждение)
    if(has(global_confirm, key) && global_confirm:key >= t,
        delete(global_confirm, key);
        global_allowed_bots:(lower(bot_name)) = t + 100; // Даем 5 секунд, чтобы бот успел зайти
        return() // Разрешаем выполнение команды
    );

    // Первый ввод (запрос подтверждения)
    global_confirm:key = t + 200;
    sound('block.note_block.bass', pos(p), 1.0, 0.5, 'player');
    print(p, '');
    print(p, format('#FF5555 [!] Внимание: ты находишься в креативе!'));
    print(p, format('#CCCCCC Бот ', '#FFD166 ' + bot_name, '#CCCCCC  скопирует режим Creative.'));
    print(p, format(
        '#72EFDD [ Подтвердить и заспавнить ]',
        '^#72EFDD Нажми (или повтори команду в течение 10с), чтобы заспавнить бота в креативе',
        '!/' + cmd
    ));
    print(p, '');
    return('cancel'); // Пытаемся отменить команду
);

__on_player_connects(p) -> (
    // Задержка 1 тик, чтобы бот успел полностью инициализироваться
    schedule(1, _(outer(p)) -> (
        if(!p || p~'gamemode_id' != 1, return());
        bn = lower(p~'name');
        
        // Если бот есть в списке разрешенных, пропускаем
        if(has(global_allowed_bots, bn) && global_allowed_bots:bn >= tick_time(),
            delete(global_allowed_bots, bn);
            return()
        );
        
        // Если это фейковый игрок и его нет в списке разрешенных — убиваем
        if(p~'player_type' == 'fake',
            run('player ' + p~'name' + ' kill');
            for(player('all'), adm = _;
                if(adm~'permission_level' >= 2,
                    print(adm, format('#FFD166 [BotGuard] ', '#CCCCCC Бот ', '#FFFFFF ' + p~'name', '#CCCCCC  заспавнился без подтверждения и был удалён.'))
                )
            )
        )
    ))
);
