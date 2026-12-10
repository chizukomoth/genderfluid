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
            // Автодополнение берет реальные файлы из папки scripts
            'suggest' -> _() -> list_files('scripts') 
        }
    },
    'command_permission' -> 'ops'
};

// Список файлов для массового обновления (можешь добавить свои)
global_default_scripts = ['rpg_sys.sc', 'vote.sc', 'sirost.sc'];

refresh_repo() -> (
    p = player();
    // Добавляем репозитории в AppStore
    run('carpet scriptsAppStore gnembon/scarpet/contents/programs');
    run('carpet scriptsAppStore chizukomoth/genderfluid/contents');
    if(p, print(p, format('#72EFDD [AutoUpdate] Кэш репозитория обновлен.')))
);

sync_file(file) -> (
    p = player();
    refresh_repo();
    
    // Задержка 2 тика, чтобы AppStore успел обновить кэш
    schedule(2, _(f, pl) -> (
        run('script download ' + f);
        
        // Ждем еще 2 тика, чтобы файл успел скачаться с GitHub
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
        for(global_default_scripts, f,
            // Скачиваем
            run('script download ' + f);
            
            // Перезагружаем с задержкой для каждого файла
            schedule(2, _(fname, plr) -> (
                app_name = replace(fname, '\\.sc$', '');
                run('script reload ' + app_name);
                if(plr, print(plr, format('#FFD166 [AutoUpdate] Обновлено: ', '#FFFFFF ' + fname)))
            ), f, pl)
        )
    ), p)
);
