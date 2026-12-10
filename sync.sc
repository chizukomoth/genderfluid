__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'refresh_repo',
        'all' -> 'sync_all',
        '<file>' -> 'sync_file'
    },
    'arguments' -> {
        'file' -> {
            'type' -> 'string',
            // Передаем ИМЯ функции, которая вернет список
            'suggest' -> 'suggest_files'
        }
    },
    'command_permission' -> 'ops'
};

// Эта функция возвращает список файлов для автодополнения
suggest_files() -> (
    ['rpg_sys.sc', 'vote.sc', 'sirost.sc']
);

// Список файлов для массового обновления
global_default_scripts = ['rpg_sys.sc', 'vote.sc', 'sirost.sc'];

refresh_repo() -> (
    p = player();
    run('carpet scriptsAppStore gnembon/scarpet/contents/programs');
    run('carpet scriptsAppStore chizukomoth/genderfluid/contents');
    if(p, print(p, format('#72EFDD [AutoUpdate] Кэш репозитория обновлен.')))
);

sync_file(file) -> (
    p = player();
    refresh_repo();
    
    schedule(2, _(f, pl) -> (
        run('script download ' + f);
        
        schedule(2, _(fname, plr) -> (
            app_name = replace(fname, '\\.sc$', '');
            run('script reload ' + app_name);
            if(plr, print(plr, format('#FFD166 [AutoUpdate] Обновлено: ', '#FFFFFF ' + fname)))
        ), f, pl)
    ), file, p)
);

sync_all() -> (
    p = player();
    refresh_repo();
    if(p, print(p, format('#FFD166 [AutoUpdate] Начинаю массовое обновление...')));
    
    schedule(2, _(pl) -> (
        // Правильный цикл for: список и лямбда _(f) -> (...)
        for(global_default_scripts, _(f) -> (
            run('script download ' + f);
            
            schedule(2, _(fname, plr) -> (
                app_name = replace(fname, '\\.sc$', '');
                run('script reload ' + app_name);
                if(plr, print(plr, format('#FFD166 [AutoUpdate] Обновлено: ', '#FFFFFF ' + fname)))
            ), f, pl)
        ))
    ), p)
);
