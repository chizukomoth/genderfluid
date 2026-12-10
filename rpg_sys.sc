__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'give_rpg_items',
        'spec add <target>' -> 'spec_add',
        'spec remove <target>' -> 'spec_remove',
        'spec list' -> 'spec_list'
    },
    'arguments' -> {
        'target' -> {'type' -> 'string'}
    },
    'command_permission' -> 'ops'
};

global_vanish = false;
global_rad_charge = 240;
global_rad_cd = 0;
global_rad_msg = 0;
global_rad_clk = 0;
global_has_rad = false;

global_inf_vanish = {};
global_inf_cd = {};
global_inf_clk = {};

global_rb = {};
global_rb_t = {};
global_px = {};
global_pz = {};
global_d = {};
global_cd = {};
global_dj = {};
global_wj = {};

global_spec_allow = {};
global_spec_prev_gm = {};
global_spec_clk = {};

saved_spec = load_app_data();
if(saved_spec != null && has(saved_spec, 'spec_allow'),
    global_spec_allow = saved_spec:'spec_allow'
);

save_spec_data() -> (
    store_app_data({'spec_allow' -> global_spec_allow})
);

run('team add rb_nocol');
run('team modify rb_nocol collisionRule never');
run('bossbar add rad_bar {"text":"☢ СТАБИЛИЗАЦИЯ ИЗОТОПА","color":"green"}');
run('bossbar set rad_bar max 240');
run('bossbar set rad_bar color green');

spec_add(target) -> (
    p = player();
    key = lower(target);
    global_spec_allow:key = true;
    save_spec_data();
    if(p, print(p, format('#72EFDD [☢ Око] ', '#FFFFFF Игрок ' + target + ' добавлен в список допуска.')))
);

spec_remove(target) -> (
    p = player();
    key = lower(target);
    if(has(global_spec_allow, key), delete(global_spec_allow, key));
    save_spec_data();
    pl = player(target);
    if(pl && pl~'gamemode_id' == 3,
        prev = global_spec_prev_gm:(pl~'name') || 'survival';
        run('gamemode ' + prev + ' ' + pl~'name');
        display_title(pl, 'actionbar', format('#FF5555 [☢ Око] Доступ отозван, возврат в тело'), 0, 35, 5)
    );
    if(p, print(p, format('#FFD166 [☢ Око] ', '#FFFFFF Игрок ' + target + ' удалён из списка допуска.')))
);

spec_list() -> (
    p = player();
    if(!p, return());
    names = keys(global_spec_allow);
    if(length(names) == 0,
        print(p, format('#888888 [☢ Око] Список допуска пуст.')),
        print(p, format('#72EFDD [☢ Око] Разрешённые игроки: ', '#FFFFFF ' + join(', ', names)))
    )
);

spec_toggle(p) -> (
    t = tick_time();
    n = p~'name';
    if(t < (global_spec_clk:n || 0), return());
    global_spec_clk:n = t + 10;
    c = pos(p);
    if(!has(global_spec_allow, lower(n)) && 2 > p~'permission_level',
        run('damage ' + n + ' 3');
        modify(p, 'effect', 'poison', 80, 1, false, false);
        modify(p, 'effect', 'nausea', 100, 0, false, false);
        particle('sculk_charge_pop', [c:0, c:1 + 1, c:2], 25, 0.4, 0.5, 0.4, 0.08);
        particle('dust{color:[0.1,1.0,0.2],scale:1.5}', [c:0, c:1 + 1, c:2], 20, 0.5, 0.5, 0.5, 0.05);
        sound('block.sculk_sensor.clicking', c, 1.2, 2.0, 'player');
        sound('block.lava.extinguish', c, 0.8, 1.5, 'player');
        display_title(p, 'actionbar', format('#FF5555 [☢ ОКО] УТЕЧКА РАДИАЦИИ // ', '#FFFFFF Доступ запрещён'), 0, 35, 5);
        return()
    );
    loop(12, k = _;
        ang = k * 30;
        particle('dust{color:[0.15,1.0,0.25],scale:1.4}', [c:0 + cos(ang)*0.9, c:1 + (k/12)*1.9, c:2 + sin(ang)*0.9], 2, 0.05, 0.05, 0.05, 0.01)
    );
    particle('sculk_soul', [c:0, c:1 + 1, c:2], 22, 0.35, 0.6, 0.35, 0.05);
    particle('spore_blossom_air', [c:0, c:1 + 1, c:2], 25, 0.5, 0.6, 0.5, 0.04);
    sound('block.sculk_sensor.clicking', c, 1.0, 1.9, 'player');
    if(p~'gamemode_id' == 3,
        prev = global_spec_prev_gm:n || 'survival';
        run('gamemode ' + prev + ' ' + n);
        sound('block.respawn_anchor.charge', c, 0.9, 1.4, 'player');
        display_title(p, 'actionbar', format('a [☢ ОКО] ', 'w ОБОЛОЧКА ВОССТАНОВЛЕНА ', 'a // ФИЗИЧЕСКОЕ ТЕЛО'), 0, 30, 5),
        gm_id = p~'gamemode_id';
        global_spec_prev_gm:n = if(gm_id == 1, 'creative', gm_id == 2, 'adventure', 'survival');
        run('gamemode spectator ' + n);
        sound('block.conduit.deactivate', c, 1.0, 1.6, 'player');
        display_title(p, 'actionbar', format('a [☢ ОКО] ', 'w РАСЩЕПЛЕНИЕ МАТЕРИИ ', 'a // РЕЖИМ СПЕКТАТОРА'), 0, 30, 5)
    )
);
