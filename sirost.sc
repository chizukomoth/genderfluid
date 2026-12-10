__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'help_cmd',
        'give <target> <type>' -> 'force_infect',
        'cure <target>' -> 'cure_player'
    },
    'arguments' -> {
        'target' -> {'type' -> 'players', 'single' -> true},
        'type' -> {'type' -> 'string', 'suggest' -> ['poisoning', 'dust_cough', 'altitude', 'swamp_fever']}
    },
    'command_permission' -> 'ops'
};

global_sick = {};
global_dust = {};

help_cmd() -> (
    p = player();
    if(p, print(p, format('#FFD166 Болезни: ', '#CCCCCC /diseases give <игрок> <poisoning|dust_cough|altitude|swamp_fever> или /diseases cure <игрок>')))
);

add_disease(p, dtype, duration) -> (
    if(!p || p~'gamemode_id' == 1 || p~'gamemode_id' == 3, return());
    n = p~'name';
    if(!has(global_sick, n), global_sick:n = {});
    if(has(global_sick:n, dtype), return());
    t = tick_time();
    global_sick:n:dtype = [t + 200, t + duration, false]
);

force_infect(target, dtype) -> (
    p = player();
    pl = player(target);
    if(!pl,
        if(p, print(p, format('#FF5555 Игрок не найден в сети.')));
        return()
    );
    add_disease(pl, dtype, 900);
    if(p, print(p, format('#72EFDD Заражён (скрытая фаза 10с): ', '#FFFFFF ' + pl~'name' + ' -> ' + dtype)))
);

cure_player(target) -> (
    p = player();
    pl = player(target);
    if(!pl,
        if(p, print(p, format('#FF5555 Игрок не найден в сети.')));
        return()
    );
    n = pl~'name';
    if(has(global_sick, n), delete(global_sick, n));
    if(has(global_dust, n), delete(global_dust, n));
    display_title(pl, 'actionbar', format('#72EFDD Все недомогания прошли'), 0, 30, 5);
    if(p, print(p, format('#72EFDD Вылечен: ', '#FFFFFF ' + n)))
);

__on_player_finishes_using_item(p, it, h) -> (
    if(!it, return());
    nm = it:0;
    n = p~'name';
    if(nm == 'milk_bucket',
        if(has(global_sick, n),
            delete(global_sick, n);
            display_title(p, 'actionbar', format('#72EFDD Молоко сняло все симптомы'), 0, 30, 5)
        );
        return()
    );
    if(nm == 'beef' || nm == 'porkchop' || nm == 'chicken' || nm == 'mutton' || nm == 'rotten_flesh' || nm == 'poisonous_potato' || nm == 'spider_eye',
        if(30 > rand(100), add_disease(p, 'poisoning', 900));
        return()
    );
    if(nm == 'cooked_beef' || nm == 'cooked_porkchop' || nm == 'cooked_chicken' || nm == 'cooked_mutton' || nm == 'baked_potato' || nm == 'sweet_berries',
        if(has(global_sick, n) && has(global_sick:n, 'poisoning'),
            delete(global_sick:n, 'poisoning');
            display_title(p, 'actionbar', format('#A3B18A Желудок успокоился'), 0, 25, 5)
        )
    );
    if(nm == 'potion',
        if(has(global_sick, n) && has(global_sick:n, 'dust_cough'),
            delete(global_sick:n, 'dust_cough');
            global_dust:n = 0;
            display_title(p, 'actionbar', format('#72EFDD Вода прочистила горло от шахтёрской пыли'), 0, 30, 5)
        )
    );
    if(nm == 'honey_bottle' || nm == 'golden_carrot' || nm == 'golden_apple',
        if(has(global_sick, n),
            if(has(global_sick:n, 'swamp_fever'), delete(global_sick:n, 'swamp_fever'));
            if(has(global_sick:n, 'altitude'), delete(global_sick:n, 'altitude'));
            display_title(p, 'actionbar', format('#FFD166 Вам стало заметно лучше'), 0, 30, 5)
        )
    )
);

__on_player_breaks_block(p, b) -> (
    if(p~'gamemode_id' == 1, return());
    bp = pos(b);
    if(30 > bp:1,
        bn = str(b);
        if(bn == 'stone' || bn == 'deepslate' || bn == 'coal_ore' || bn == 'deepslate_coal_ore' || bn == 'gravel' || bn == 'tuff',
            n = p~'name';
            global_dust:n = (global_dust:n || 0) + 1;
            if(global_dust:n >= 45,
                global_dust:n = 0;
                add_disease(p, 'dust_cough', 800)
            )
        )
    )
);

__on_player_takes_damage(p, a, s, e) -> (
    if(!e, return());
    et = e~'type';
    if(et == 'zombie' || et == 'drowned' || et == 'husk' || et == 'witch',
        bm = biome(pos(p));
        if((bm == 'swamp' || bm == 'mangrove_swamp') && 20 > rand(100),
            add_disease(p, 'swamp_fever', 1000)
        )
    )
);
__on_tick() -> (
    t = tick_time();
    if(t % 20 != 0, return());

    for(player('all'), pl = _;
        if(pl~'gamemode_id' == 0 || pl~'gamemode_id' == 2,
            c = pos(pl);
            n = pl~'name';
            if(c:1 > 155 && rand(25) == 0,
                add_disease(pl, 'altitude', 600)
            );
            if(global_dust:n && global_dust:n > 0 && sky_light(c) > 12,
                global_dust:n = max(0, global_dust:n - 2)
            )
        )
    );

    if(length(global_sick) == 0, return());
    for(pairs(global_sick), p_entry = _;
        n = p_entry:0;
        dmap = p_entry:1;
        pl = player(n);
        if(!pl || length(dmap) == 0,
            delete(global_sick, n),
            c = pos(pl);
            for(pairs(copy(dmap)), d_entry = _;
                dtype = d_entry:0;
                info = d_entry:1;
                rev_t = info:0;
                end_t = info:1;
                shown = info:2;

                cured = false;
                if(dtype == 'dust_cough' && sky_light(c) > 13 && t % 60 == 0,
                    end_t = end_t - 80
                );
                if(dtype == 'altitude' && 140 > c:1,
                    cured = true;
                    display_title(pl, 'actionbar', format('#72EFDD На низкой высоте дышать стало легко'), 0, 30, 5)
                );

                if(t >= end_t || cured,
                    if(!cured && shown,
                        display_title(pl, 'actionbar', format('#888888 Организм справился с недомоганием'), 0, 30, 5)
                    );
                    delete(global_sick:n, dtype),
                    if(t >= rev_t,
                        if(!shown,
                            shown = true;
                            msg = if(dtype == 'poisoning', '#A3B18A В животе нехорошо заурчало...',
                                  if(dtype == 'dust_cough', '#666666 В лёгких першит от угольной пыли...',
                                  if(dtype == 'altitude', '#90E0EF На высоте кружится голова...',
                                  '#E07A5F Вас бросает то в жар, то в озноб...')));
                            display_title(pl, 'actionbar', format(msg), 0, 35, 5)
                        );

                        if(dtype == 'poisoning' && t % 120 == 0,
                            sound('entity.zombie.ambient', c, 0.25, 0.5, 'player');
                            modify(pl, 'effect', 'nausea', 70, 0, false, false);
                            if(pl~'hunger' > 6, modify(pl, 'hunger', pl~'hunger' - 1))
                        );

                        if(dtype == 'dust_cough',
                            particle('smoke', [c:0, c:1 + 1.4, c:2], 2, 0.15, 0.15, 0.15, 0.01);
                            if(t % 80 == 0,
                                sound('entity.panda.sneeze', c, 0.4, 0.7, 'player');
                                modify(pl, 'pitch', pl~'pitch' + 5);
                                modify(pl, 'effect', 'mining_fatigue', 30, 0, false, false)
                            )
                        );

                        if(dtype == 'altitude' && t % 60 == 0,
                            modify(pl, 'effect', 'slowness', 50, 0, false, false);
                            sound('entity.warden.heartbeat', c, 0.35, 1.2, 'player')
                        );

                        if(dtype == 'swamp_fever' && t % 80 == 0,
                            if(rand(2) == 0,
                                particle('flame', [c:0, c:1 + 1.0, c:2], 5, 0.3, 0.4, 0.3, 0.01);
                                sound('block.fire.extinguish', c, 0.2, 1.5, 'player'),
                                particle('snowflake', [c:0, c:1 + 1.2, c:2], 6, 0.3, 0.4, 0.3, 0.01);
                                modify(pl, 'freezing_ticks', 80)
                            )
                        );

                        global_sick:n:dtype = [rev_t, end_t, shown]
                    )
                )
            )
        )
    )
);
