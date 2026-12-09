__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'refresh_repo',
        '<file>' -> 'sync_file'
    },
    'arguments' -> {
        'file' -> {'type' -> 'string', 'suggest' -> ['rpg_sys.sc', 'vote.sc', 'sirost.sc']}
    },
    'command_permission' -> 'ops'
};

refresh_repo() -> (
    p = player();
    run('carpet scriptsAppStore gnembon/scarpet/contents/programs');
    run('carpet setDefault scriptsAppStore chizukomoth/genderfluid/contents');
    if(p, print(p, format('#72EFDD Кэш репозитория сброшен.')))
);

sync_file(file) -> (
    p = player();
    refresh_repo();
    schedule(5, _(outer(file), outer(p)) -> (
        run('script download ' + file);
        app_name = replace(file, '\\.sc$', '');
        run('script reload ' + app_name);
        if(p, print(p, format('#FFD166 Обновлено: ', '#FFFFFF ' + file)))
    ))
);
