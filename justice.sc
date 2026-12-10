__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'give_tools',
        'book' -> 'give_guide_book',
        'set <time_str> <reason>' -> 'set_verdict',
        'preset <time_str>' -> 'set_time_only',
        'reason <reason>' -> 'set_reason_only'
    },
    'arguments' -> {
        'time_str' -> {'type' -> 'string', 'suggest' -> ['perm', '10m', '1h', '1d', '7d']},
        'reason' -> {'type' -> 'text'}
    },
    'command_permission' -> 'all'
};

global_judge_cfg = {};
global_executing = {};

spawn_blood_effect(pp, intensity) -> (
    num_dust = round(15 * intensity);
    num_block = round(10 * intensity);
    num_crit = round(8 * intensity);
    particle('dust', pp, num_dust, 0.5, 0.5, 0.5, 0.1, [1.0, 0.0, 0.0, 1.0]);
    particle('block', pp, num_block, 0.6, 0.6, 0.6, 0.2, 'redstone_block');
    particle('crit', pp, num_crit, 0.4, 0.4, 0.4, 0.15);
);

is_judge(p) -> (
    p && (p~'permission_level' >= 2 || query(p, 'has_scoreboard_tag', 'judge'))
);

get_cfg(p) -> (
    n = p~'name';
    if(!has(global_judge_cfg, n),
        global_judge_cfg:n = {'mode' -> 0, 'time' -> '1h', 'reason' -> 'Нарушение правил сервера'}
    );
    global_judge_cfg:n
);

give_book_to(nm) -> (
    p1 = '{"text":"КОДЕКС СУДЬИ\\n\\n","bold":true,"color":"gold"},{"text":"1. Смена режима:\\n","bold":true,"color":"dark_aqua"},{"text":"ПКМ Молотом в воздух меняет режим:\\n• Варн\\n• Мут\\n• Кик\\n• Бан (срок)\\n• Пермабан","color":"black"}';
    p2 = '{"text":"2. Настройка:\\n","bold":true,"color":"dark_aqua"},{"text":"Shift + ПКМ Молотом открывает быстрое меню выбора времени и причины.\\n\\nВручную:\\n","color":"black"},{"text":"/justice set <время> <причина>","color":"dark_red"}';
    p3 = '{"text":"3. Приговор:\\n","bold":true,"color":"dark_aqua"},{"text":"Удар ЛКМ Молотом по игроку запускает казнь и вызывает серверную команду.\\n\\nФормат времени:\\n30s, 15m, 2h, 7d или perm (навсегда).","color":"black"}';
    run('give ' + nm + ' minecraft:written_book[minecraft:written_book_content={title:"Кодекс Судьи",author:"Верховный Суд",pages:[[' + p1 + '],[' + p2 + '],[' + p3 + ']]}] 1')
);

give_hammer_to(nm) -> (
    run('give ' + nm + ' minecraft:mace[minecraft:custom_name={"text":"Молот Правосудия","color":"#FFD166","italic":false},minecraft:lore=[{"text":"ЛКМ по игроку — привести приговор в исполнение","color":"#AAAAAA","italic":false},{"text":"ПКМ — сменить режим (Варн / Мут / Кик / Бан / Пермач)","color":"#72EFDD","italic":false},{"text":"Shift + ПКМ — открыть настройку времени и причины","color":"#FFD166","italic":false}],minecraft:enchantment_glint_override=true,minecraft:custom_data={justice_hammer:1b}] 1')
);

give_guide_book() -> (
    p = player();
    if(p, give_book_to(p~'name'))
);

give_tools() -> (
    p = player();
    if(!p || 2 > p~'permission_level',
        if(p, print(p, format('#FF5555 Доступно только операторам сервера.')));
        return()
    );
    nm = p~'name';
    give_hammer_to(nm);
    run('give ' + nm + ' minecraft:netherite_sword[minecraft:custom_name={"text":"Клинок Просвещения","color":"#72EFDD","italic":false},minecraft:lore=[{"text":"Только для операторов","color":"#FF5555","italic":false},{"text":"Удар по игроку посвящает его в Судьи","color":"#AAAAAA","italic":false}],minecraft:enchantment_glint_override=true,minecraft:custom_data={enlighten_blade:1b}] 1');
    give_book_to(nm)
);

open_settings_menu(p) -> (
    cfg = get_cfg(p);
    modes = ['ВАРН', 'МУТ', 'КИК', 'БАН', 'ПЕРМАБАН'];
    print(p, '');
    print(p, format('#FFD166 Настройка Молота Правосудия:'));
    print(p, format('#AAAAAA  Текущий режим: ', '#FFFFFF ' + modes:(cfg:'mode')));
    print(p, format('#AAAAAA  Срок: ', '#72EFDD ' + cfg:'time', '#AAAAAA  | Причина: ', '#FFFFFF ' + cfg:'reason'));
    print(p, format(
        '#72EFDD  [10 мин]', '!/justice preset 10m', '^#72EFDD Поставить 10m',
        '  ',
        '#72EFDD [1 час]', '!/justice preset 1h', '^#72EFDD Поставить 1h',
        '  ',
        '#72EFDD [1 день]', '!/justice preset 1d', '^#72EFDD Поставить 1d',
        '  ',
        '#72EFDD [7 дней]', '!/justice preset 7d', '^#72EFDD Поставить 7d',
        '  ',
        '#FF5555 [Навсегда]', '!/justice preset perm', '^#FF5555 Поставить perm'
    ));
    print(p, format(
        '#FFD166  [Изменить срок и причину вручную]',
        '?/justice set ' + cfg:'time' + ' ',
        '^#FFD166 Нажми, чтобы вписать свой срок и причину'
    ));
    print(p, '')
);

set_verdict(time_str, reason) -> (
    p = player();
    if(!is_judge(p), return());
    cfg = get_cfg(p);
    cfg:'time' = time_str;
    cfg:'reason' = reason;
    sound('ui.button.click', pos(p), 0.7, 1.4, 'player');
    print(p, format('#72EFDD Настройки обновлены: ', '#FFFFFF срок ' + time_str + ', причина: ' + reason))
);

set_time_only(time_str) -> (
    p = player();
    if(!is_judge(p), return());
    cfg = get_cfg(p);
    cfg:'time' = time_str;
    sound('ui.button.click', pos(p), 0.7, 1.4, 'player');
    display_title(p, 'actionbar', format('#72EFDD Срок наказания: ', '#FFFFFF ' + time_str), 0, 25, 5)
);

set_reason_only(reason) -> (
    p = player();
    if(!is_judge(p), return());
    cfg = get_cfg(p);
    cfg:'reason' = reason;
    sound('ui.button.click', pos(p), 0.7, 1.4, 'player');
    display_title(p, 'actionbar', format('#72EFDD Причина: ', '#FFFFFF ' + reason), 0, 25, 5)
);

__on_player_uses_item(p, it, h) -> (
    if(!it || !it:2, return());
    cd = it:2:'components':'minecraft:custom_data';
    if(!cd || cd:'justice_hammer' != 1, return());
    if(!is_judge(p),
        display_title(p, 'actionbar', format('#FF5555 Молот слишком тяжёл для простого смертного'), 0, 25, 5);
        return('cancel')
    );
    if(p~'sneaking',
        open_settings_menu(p);
        return('cancel')
    );
    cfg = get_cfg(p);
    cfg:'mode' = (cfg:'mode' + 1) % 5;
    modes = ['ВАРН (Предупреждение)', 'МУТ (Блокировка чата)', 'КИК (Исключение)', 'БАН (Временный)', 'ПЕРМАБАН (Казнь навсегда)'];
    colors = ['#FFD166', '#90E0EF', '#F4A261', '#E76F51', '#FF2A55'];
    m = cfg:'mode';
    sound('block.anvil.place', pos(p), 0.6, 1.1 + m * 0.15, 'player');
    display_title(p, 'actionbar', format(colors:m + ' Режим: ' + modes:m), 0, 35, 5);
    return('cancel')
);

enlighten_player(judge_op, target) -> (
    tname = target~'name';
    if(query(target, 'has_scoreboard_tag', 'judge'),
        print(judge_op, format('#FFD166 Игрок ' + tname + ' уже является Судьёй.'));
        return()
    );
    run('tag ' + tname + ' add judge');
    tp = pos(target);
    sound('ui.toast.challenge_complete', tp, 1.5, 1.0, 'player');
    sound('block.beacon.activate', tp, 1.5, 1.2, 'player');
    modify(target, 'effect', 'levitation', 35, 1, false, false);
    modify(target, 'effect', 'glowing', 80, 0, false, false);

    loop(35, k = _;
        schedule(k, _(outer(target), outer(k)) -> (
            if(!target, return());
            c = pos(target);
            ang = k * 24;
            rad = 1.6 - (k / 35) * 1.1;
            particle('end_rod', [c:0 + cos(ang)*rad, c:1 + (k/35)*2.4, c:2 + sin(ang)*rad], 2, 0.05, 0.05, 0.05, 0.01);
            particle('totem_of_undying', [c:0, c:1 + 1.2, c:2], 3, 0.4, 0.6, 0.4, 0.05)
        ))
    );

    schedule(36, _(outer(target), outer(tname)) -> (
        if(!target, return());
        c = pos(target);
        spawn('lightning_bolt', c, '{effect:1b}');
        particle('explosion_emitter', [c:0, c:1 + 1.0, c:2], 1, 0, 0, 0, 0);
        sound('entity.player.levelup', c, 1.5, 0.8, 'player');
        spawn_blood_effect([c:0, c:1 + 0.5, c:2], 0.8);
        give_hammer_to(tname);
        give_book_to(tname);
        display_title(target, 'title', format('#FFD166 ВЫ ПОСВЯЩЕНЫ В СУДЬИ'), 10, 50, 15);
        display_title(target, 'subtitle', format('#CCCCCC Прочтите Кодекс Судьи в инвентаре'), 10, 50, 15);
        run('tellraw @a ["",{"text":"[ПРАВОСУДИЕ] ","color":"#FFD166"},{"text":"Игрок ","color":"#CCCCCC"},{"text":"' + tname + '","color":"#FFFFFF"},{"text":" прошёл просвещение и стал новым Судьёй!","color":"#CCCCCC"}]')
    ))
);

execute_punishment(judge, target, cfg) -> (
    tname = target~'name';
    jname = judge~'name';
    mode = cfg:'mode';
    t_str = cfg:'time';
    reason = cfg:'reason';

    if(mode == 0,
        tp = pos(target);
        sound('block.anvil.land', tp, 1.0, 1.4, 'player');
        particle('flame', [tp:0, tp:1 + 1.0, tp:2], 20, 0.4, 0.5, 0.4, 0.05);
        display_title(target, 'title', format('#FFD166 ПРЕДУПРЕЖДЕНИЕ'), 5, 45, 10);
        display_title(target, 'subtitle', format('#FFFFFF ' + reason), 5, 45, 10);
        run('execute as ' + jname + ' run warn ' + tname + ' ' + reason);
        return()
    );

    if(mode == 1,
        tp = pos(target);
        sound('entity.elder_guardian.curse', tp, 1.0, 1.3, 'player');
        particle('squid_ink', [tp:0, tp:1 + 1.4, tp:2], 25, 0.3, 0.3, 0.3, 0.03);
        display_title(target, 'title', format('#90E0EF ВАМ ВЫДАН МУТ (' + t_str + ')'), 5, 45, 10);
        display_title(target, 'subtitle', format('#FFFFFF ' + reason), 5, 45, 10);
        run('execute as ' + jname + ' run mute ' + tname + ' ' + t_str + ' ' + reason);
        return()
    );

    if(mode == 2,
        tp = pos(target);
        sound('entity.generic.explode', tp, 1.2, 1.2, 'player');
        particle('cloud', [tp:0, tp:1 + 1.0, tp:2], 35, 0.5, 0.6, 0.5, 0.15);
        modify(target, 'motion', [0, 1.8, 0]);
        spawn_blood_effect([tp:0, tp:1 + 1.0, tp:2], 1.2);
        schedule(10, _(outer(tname), outer(reason), outer(jname)) -> (
            if(!tname, return());
            run('execute as ' + jname + ' run kick ' + tname + ' ' + reason)
        ));
        return()
    );

    if(has(global_executing, tname), return());
    global_executing:tname = true;
    is_perm = (mode == 4);
    tp = pos(target);

    run('playsound aeterna:aeterna.bansound master ' + tname + ' ' + tp:0 + ' ' + tp:1 + ' ' + tp:2 + ' 10.0 1.0');
    sound('entity.wither.spawn', tp, 1.5, 0.6, 'player');
    modify(target, 'effect', 'slowness', 100, 10, false, false);
    modify(target, 'effect', 'levitation', 65, 1, false, false);
    modify(target, 'effect', 'darkness', 90, 0, false, false);

    if(is_perm,
        run('shake at ' + floor(tp:0) + ' ' + floor(tp:1) + ' ' + floor(tp:2) + ' 40 0.8 65 2');
        display_title(target, 'title', format('#FF2A55 ВЕЧНОЕ ИЗГНАНИЕ'), 5, 60, 10);
        display_title(target, 'subtitle', format('#FFFFFF ' + reason), 5, 60, 10),
        run('shake at ' + floor(tp:0) + ' ' + floor(tp:1) + ' ' + floor(tp:2) + ' 25 0.45 55 2');
        display_title(target, 'title', format('#E76F51 ПРИГОВОР: БАН (' + t_str + ')'), 5, 55, 10);
        display_title(target, 'subtitle', format('#FFFFFF ' + reason), 5, 55, 10)
    );

    loop(60, step = _;
        schedule(step, _(outer(target), outer(step), outer(is_perm)) -> (
            if(!target, return());
            c = pos(target);
            if(is_perm,
                ang1 = step * 28;
                ang2 = ang1 + 180;
                r = 2.6 - (step / 60) * 2.1;
                particle('soul_fire_flame', [c:0 + cos(ang1)*r, c:1 + 0.5, c:2 + sin(ang1)*r], 3, 0.05, 0.2, 0.05, 0.02);
                particle('crimson_spore', [c:0 + cos(ang2)*r, c:1 + 1.2, c:2 + sin(ang2)*r], 6, 0.2, 0.4, 0.2, 0.05);
                particle('ominous_spawning', [c:0, c:1 + 1.0, c:2], 5, 0.4, 0.5, 0.4, 0.04);
                if(step % 15 == 0,
                    spawn('lightning_bolt', [c:0 + cos(ang1)*2.5, c:1, c:2 + sin(ang1)*2.5], '{effect:1b}')
                ),
                ang = step * 20;
                r = 1.8 - (step / 60) * 1.2;
                particle('flame', [c:0 + cos(ang)*r, c:1 + 0.8, c:2 + sin(ang)*r], 2, 0.05, 0.1, 0.05, 0.01);
                particle('smoke', [c:0, c:1 + 1.0, c:2], 4, 0.3, 0.4, 0.3, 0.02)
            )
        ))
    );

    schedule(62, _(outer(target), outer(tname), outer(jname), outer(t_str), outer(reason), outer(is_perm)) -> (
        delete(global_executing, tname);
        if(target,
            fc = pos(target);
            spawn('lightning_bolt', fc, '{effect:1b}');
            if(is_perm,
                particle('explosion_emitter', fc, 2, 0.5, 0.5, 0.5, 0);
                particle('sonic_boom', [fc:0, fc:1 + 1.0, fc:2], 1, 0, 0, 0, 0);
                sound('entity.warden.sonic_boom', fc, 2.0, 0.5, 'player');
                sound('entity.dragon_fireball.explode', fc, 2.0, 0.5, 'player'),
                particle('explosion', [fc:0, fc:1 + 1.0, fc:2], 8, 0.4, 0.4, 0.4, 0.05);
                sound('entity.generic.explode', fc, 1.5, 0.7, 'player')
            );
            spawn_blood_effect([fc:0, fc:1 + 0.8, fc:2], 2.0)
        );
        if(is_perm || t_str == 'perm',
            run('execute as ' + jname + ' run ban ' + tname + ' ' + reason),
            run('execute as ' + jname + ' run ban ' + tname + ' ' + t_str + ' ' + reason)
        )
    ))
);

__on_player_attacks_entity(p, e) -> (
    if(e~'type' != 'player', return());
    it = p~'holds';
    if(!it || !it:2, return());
    cd = it:2:'components':'minecraft:custom_data';
    if(!cd, return());

    if(cd:'enlighten_blade' == 1,
        if(2 > p~'permission_level',
            display_title(p, 'actionbar', format('#FF5555 Клинком Просвещения владеют только Операторы'), 0, 25, 5);
            return('cancel')
        );
        enlighten_player(p, e);
        return('cancel')
    );

    if(cd:'justice_hammer' == 1,
        if(!is_judge(p),
            display_title(p, 'actionbar', format('#FF5555 Вы не Судья'), 0, 25, 5);
            return('cancel')
        );
        cfg = get_cfg(p);
        execute_punishment(p, e, cfg);
        return('cancel')
    )
);
