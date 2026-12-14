__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'cmd_status',
        'status' -> 'cmd_status',
        'list' -> 'cmd_list',
        'add <file>' -> 'cmd_add',
        'remove <file>' -> 'cmd_remove',
        'repos' -> 'cmd_repos',
        'refresh' -> 'cmd_refresh',
        'sync' -> 'cmd_sync_all',
        'sync <file>' -> 'cmd_sync_file'
    },
    'arguments' -> {
        'file' -> {
            'type' -> 'string',
            'suggest' -> ['rpg_sys.sc', 'vote.sc', 'sirost.sc']
        }
    },
    'command_permission' -> 'ops'
};

global_repos = ['gnembon/scarpet/contents/programs', 'chizukomoth/genderfluid/contents'];
global_default_scripts = ['rpg_sys.sc', 'vote.sc', 'sirost.sc'];
global_sync_busy = false;
global_sync_log = [];

is_tracked(fname) -> (
    index_of(global_default_scripts, fname) != null
);

download_from_repos(fname) -> (
    for(global_repos, (
        run('carpet scriptsAppStore ' + _);
        run('script download ' + fname);
    ));
);

reload_script(fname) -> (
    app_name = replace(fname, '\\.sc$', '');
    run('script reload ' + app_name);
);

log_add(fname) -> (
    global_sync_log = push(global_sync_log, fname);
    if(length(global_sync_log) > 5, (
        global_sync_log = slice(global_sync_log, length(global_sync_log) - 5);
    ));
);

cmd_status() -> (
    p = player();
    if(!p, return());
    print(p, format('#72EFDD === AutoUpdate ==='));
    print(p, format('#AAAAAA Scripts (' + length(global_default_scripts) + '): ', '#FFFFFF ' + join(', ', global_default_scripts)));
    print(p, format('#AAAAAA Repos (' + length(global_repos) + '):'));
    for(global_repos, (
        print(p, format('#AAAAAA   ', '#FFFFFF ' + _));
    ));
    busy = if(global_sync_busy, '#FF5555 BUSY', '#55FF55 IDLE');
    print(p, format('#AAAAAA State: ', busy));
    if(length(global_sync_log) > 0, (
        print(p, format('#AAAAAA Recent syncs:'));
        for(global_sync_log, (
            print(p, format('#AAAAAA   ', '#FFFFFF ' + _));
        ));
    ));
);

cmd_list() -> (
    p = player();
    if(!p, return());
    if(length(global_default_scripts) == 0, (
        print(p, format('#FF5555 No scripts tracked.'));
        return();
    ));
    i = 1;
    for(global_default_scripts, (
        print(p, format('#AAAAAA ' + i + '. ', '#FFFFFF ' + _));
        i += 1;
    ));
);

cmd_add(file) -> (
    p = player();
    if(!p, return());
    if(!(file ~ '.*\\.sc$'), (
        file = file + '.sc';
    ));
    if(is_tracked(file), (
        print(p, format('#FF5555 Already tracked: ' + file));
        return();
    ));
    global_default_scripts = push(global_default_scripts, file);
    print(p, format('#55FF55 Added: ', '#FFFFFF ' + file));
);

cmd_remove(file) -> (
    p = player();
    if(!p, return());
    if(!is_tracked(file), (
        print(p, format('#FF5555 Not tracked: ' + file));
        return();
    ));
    global_default_scripts = filter(global_default_scripts, _ != file);
    print(p, format('#55FF55 Removed: ', '#FFFFFF ' + file));
);

cmd_repos() -> (
    p = player();
    if(!p, return());
    print(p, format('#72EFDD === Repositories ==='));
    i = 1;
    for(global_repos, (
        print(p, format('#AAAAAA ' + i + '. ', '#FFFFFF ' + _));
        i += 1;
    ));
);

cmd_refresh() -> (
    p = player();
    for(global_repos, (
        run('carpet scriptsAppStore ' + _);
    ));
    if(p, print(p, format('#72EFDD Cache refreshed (' + length(global_repos) + ' repos).')));
);

cmd_sync_file(file) -> (
    p = player();
    if(!p, return());
    if(global_sync_busy, (
        print(p, format('#FF5555 Sync already in progress.'));
        return();
    ));
    global_sync_busy = true;
    print(p, format('#72EFDD Syncing: ', '#FFFFFF ' + file));
    
    schedule(2, _(f, plr) -> (
        download_from_repos(f);
        schedule(15, _(fname, pl) -> (
            reload_script(fname);
            log_add(fname);
            global_sync_busy = false;
            if(pl, print(pl, format('#FFD166 [AutoUpdate] ', '#55FF55 OK ', '#FFFFFF ' + fname)));
        ), f, plr);
    ), file, p);
);

cmd_sync_all() -> (
    p = player();
    if(!p, return());
    if(global_sync_busy, (
        print(p, format('#FF5555 Sync already in progress.'));
        return();
    ));
    if(length(global_default_scripts) == 0, (
        print(p, format('#FF5555 No scripts to sync.'));
        return();
    ));
    global_sync_busy = true;
    total = length(global_default_scripts);
    print(p, format('#72EFDD Syncing ' + total + ' scripts...'));
    
    schedule(2, _(scripts_list, plr) -> (
        for(scripts_list, (
            download_from_repos(_);
        ));
        schedule(20, _(scripts_list2, pl) -> (
            for(scripts_list2, (
                reload_script(_);
                log_add(_);
            ));
            global_sync_busy = false;
            if(pl, print(pl, format('#72EFDD [AutoUpdate] Sync complete: ' + length(scripts_list2) + ' scripts.')));
        ), scripts_list, plr);
    ), global_default_scripts, p);
);
