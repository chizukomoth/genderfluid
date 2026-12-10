__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        '' -> 'give_tools',
        'book' -> 'give_guide_book',
        'pardon_scroll' -> 'give_pardon_only',
        'set <time_str> <reason>' -> 'set_verdict',
        'preset <time_str>' -> 'set_time_only',
        'reason <reason>' -> 'set_reason_only',
        'pardon <target_name>' -> 'cmd_pardon',
        'unmute <target_name>' -> 'cmd_unmute',
        'unwarn <target_name>' -> 'cmd_unwarn',
        'summon <target_name>' -> 'cmd_summon'
    },
    'arguments' -> {
        'time_str' -> {'type' -> 'string', 'suggest' -> ['perm', '10m', '1h', '1d', '7d']},
        'reason' -> {'type' -> 'text'},
        'target_name' -> {'type' -> 'string'}
    },
    'command_permission' -> _(p) -> if(!p, true, p~'permission_level' >= 2 || query(p, 'has_scoreboard_tag', 'judge'))
};

global_judge_cfg = {};
global_executing = {};

is_judge(p) -> (
    p && (p~'permission_level' >= 2 || query(p, 'has_scoreboard_tag', 'judge'))
);

is_hammer(it) -> (
    it != null && it:2 != null && it:2:'components':'minecraft:custom_data':'justice_hammer' == 1
);

is_pardon_scroll(it) -> (
    it != null && it:2 != null && it:2:'components':'minecraft:custom_data':'pardon_scroll' == 1
);

spawn_blood(pp, intensity) -> (
    cnt = max(1, floor(16 * intensity + 0.5));
    particle('dust{color:[0.85,0.02,0.02],scale:1.4}', pp, cnt, 0.45, 0.55, 0.45, 0.04);
    particle('block{block_state:"minecraft:redstone_block"}', pp, max(1, floor(10 * intensity)), 0.4, 0.5, 0.4, 0.12);
    particle('crit', pp, max(1, floor(8 * intensity)), 0.4, 0.4, 0.4, 0.18);
    pieces = min(6, max(2, floor(3 * intensity)));
    loop(pieces,
        ang = rand(360);
        spd = 0.15 + rand(0.25);
        vx = cos(ang) * spd;
        vz = sin(ang) * spd;
        vy = 0.25 + rand(0.3);
        mat = if(rand(2) == 0, 'minecraft:red_concrete', 'minecraft:redstone_block');
        bd = spawn('item_display', pp, '{item:{id:"' + mat + '",count:1},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.22f,0.12f,0.22f]}}');
        if(bd,
            loop(14, st = _;
                schedule(st + 1, _(outer(bd), outer(vx), outer(vz), outer(vy), outer(st)) -> (
                    if(!bd || bd~'removed', return());
                    cp = pos(bd);
                    ny = cp:1 + vy - st * 0.045;
                    if(air([cp:0 + vx, ny, cp:2 + vz]),
                        modify(bd, 'pos', [cp:0 + vx, ny, cp:2 + vz])
                    )
                ))
            );
            schedule(45 + rand(20), _(outer(bd)) -> if(bd && !bd~'removed', modify(bd, 'remove')))
        )
    )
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
    p3 = '{"text":"3. Приговор:\\n","bold":true,"color":"dark_aqua"},{"text":"Удар ЛКМ Молотом по игроку запускает казнь и вызывает серверную команду.\\n\\nЗавет Помилования:\\nПКМ свитком открывает меню разбана, снятия мута и призыва.","color":"black"}';
    run('give ' + nm + ' minecraft:written_book[minecraft:written_book_content={title:"Кодекс Судьи",author:"Верховный Суд",pages:[[' + p1 + '],[' + p2 + '],[' + p3 + ']]}] 1')
);

give_hammer_to(nm) -> (
    run('give ' + nm + ' minecraft:mace[minecraft:custom_name={"text":"Молот Правосудия","color":"#FFD166","italic":false},minecraft:lore=[{"text":"ЛКМ по игроку — привести приговор в исполнение","color":"#AAAAAA","italic":false},{"text":"ПКМ — сменить режим (Варн / Мут / Кик / Бан / Пермач)","color":"#72EFDD","italic":false},{"text":"Shift + ПКМ — открыть настройку времени и причины","color":"#FFD166","italic":false}],minecraft:enchantment_glint_override=true,minecraft:custom_data={justice_hammer:1b}] 1')
);

give_pardon_to(nm) -> (
    run('give ' + nm + ' minecraft:paper[minecraft:custom_name={"text":"Завет Помилования","color":"#72EFDD","italic":false},minecraft:lore=[{"text":"ПКМ — открыть свиток милосердия","color":"#AAAAAA","italic":false},{"text":"Разбан, снятие мута/варна и призыв игрока","color":"#FFD166","italic":false}],minecraft:enchantment_glint_override=true,minecraft:custom_data={pardon_scroll:1b}] 1')
);

give_guide_book() -> (
    p = player();
    if(is_judge(p), give_book_to(p~'name'))
);

give_pardon_only() -> (
    p = player();
    if(is_judge(p), give_pardon_to(p~'name'))
);

give_tools() -> (
    p = player();
    if(!p || 2 > p~'permission_level',
        if(p, print(p, format('#FF5555 Доступно только операторам сервера.')));
        return()
    );
    nm = p~'name';
    give_hammer_to(nm);
    give_pardon_to(nm);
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

open_pardon_menu(p) -> (
    print(p, '');
    print(p, format('#72EFDD Завет Помилования — выбери действие:'));
    print(p, format(
        '#FFD166  [Разбанить]', '?/justice pardon ', '^#FFD166 Вписать ник для разбана (/pardon)',
        '  ',
        '#90E0EF [Снять мут]', '?/justice unmute ', '^#90E0EF Вписать ник для снятия мута (/unmute)',
        '  ',
        '#A3B18A [Снять варн]', '?/justice unwarn ', '^#A3B18A Вписать ник для снятия варна (/unwarn)'
    ));
    online = filter(player('all'), _~'name' != p~'name');
    if(length(online) > 0,
        print(p, format('#AAAAAA  Призвать игрока к себе:'));
        for(online, pl = _;
            nm = pl~'name';
            print(p, format('#72EFDD   • ' + nm, '!/justice summon ' + nm, '^#72EFDD Нажми, чтобы телепортировать ' + nm + ' к себе'))
        )
    );
    print(p, '')
);

cmd_pardon(target_name) -> (
    p = player();
    if(!is_judge(p), return());
    jname = p~'name';
    run('pardon ' + target_name);
    sound('ui.toast.challenge_complete', pos(p), 1.0, 1.2, 'player');
    run('tellraw @a ["",{"text":"[ПОМИЛОВАНИЕ] ","color":"#72EFDD"},{"text":"Судья ' + jname + ' даровал прощение игроку ","color":"#CCCCCC"},{"text":"' + target_name + '","color":"#FFFFFF"},{"text":" (разбан).","color":"#CCCCCC"}]')
);

cmd_unmute(target_name) -> (
    p = player();
    if(!is_judge(p), return());
    jname = p~'name';
    run('unmute ' + target_name);
    tp_pl = player(target_name);
    if(tp_pl,
        c = pos(tp_pl);
        particle('totem_of_undying', [c:0, c:1 + 1.2, c:2], 25, 0.4, 0.6, 0.4, 0.05);
        sound('entity.player.levelup', c, 1.0, 1.3, 'player');
        display_title(tp_pl, 'actionbar', format('#72EFDD Судья ' + jname + ' снял с вас мут'), 0, 35, 5)
    );
    print(p, format('#72EFDD Снят мут с игрока: ', '#FFFFFF ' + target_name))
);

cmd_unwarn(target_name) -> (
    p = player();
    if(!is_judge(p), return());
    run('unwarn ' + target_name);
    sound('entity.experience_orb.pickup', pos(p), 0.8, 1.3, 'player');
    print(p, format('#72EFDD Снято предупреждение с игрока: ', '#FFFFFF ' + target_name))
);

cmd_summon(target_name) -> (
    p = player();
    if(!is_judge(p), return());
    pl = player(target_name);
    if(!pl,
        print(p, format('#FF5555 Игрок ' + target_name + ' не в сети.'));
        return()
    );
    dest = pos(p);
    old_p = pos(pl);
    particle('reverse_portal', [old_p:0, old_p:1 + 1.0, old_p:2], 30, 0.4, 0.8, 0.4, 0.05);
    sound('entity.enderman.teleport', old_p, 1.0, 1.0, 'player');
    modify(pl, 'pos', dest);
    particle('totem_of_undying', [dest:0, dest:1 + 1.0, dest:2], 25, 0.4, 0.7, 0.4, 0.05);
    sound('entity.enderman.teleport', dest, 1.0, 1.2, 'player');
    display_title(pl, 'actionbar', format('#72EFDD Вы призваны на суд к ', '#FFFFFF ' + p~'name'), 0, 35, 5);
    print(p, format('#72EFDD Игрок призван: ', '#FFFFFF ' + target_name))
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

__on_tick() -> (
    if(tick_time() % 10 != 0, return());
    for(player('all'), p = _;
        if(!is_judge(p),
            for(range(41), slot = _;
                it = inventory_get(p, slot);
                if(is_hammer(it),
                    inventory_set(p, slot, 0);
                    c = pos(p);
                    l = p~'look';
                    drop = spawn('item', [c:0 + l:0*0.8, c:1 + 1.2, c:2 + l:2*0.8], '{PickupDelay:40,Item:{id:"minecraft:mace",count:1,components:{"minecraft:custom_name":{"text":"Молот Правосудия","color":"#FFD166","italic":false},"minecraft:lore":[{"text":"ЛКМ по игроку — привести приговор в исполнение","color":"#AAAAAA","italic":false},{"text":"ПКМ — сменить режим (Варн / Мут / Кик / Бан / Пермач)","color":"#72EFDD","italic":false},{"text":"Shift + ПКМ — открыть настройку времени и причины","color":"#FFD166","italic":false}],"minecraft:enchantment_glint_override":true,"minecraft:custom_data":{"justice_hammer":1b}}}}');
                    if(drop, modify(drop, 'motion', [l:0*0.3, 0.25, l:2*0.3]));
                    sound('entity.item.break', c, 0.8, 0.7, 'player');
                    display_title(p, 'actionbar', format('#FF5555 Молот Правосудия отвергает вас — нужен статус Судьи'), 0, 35, 5)
                )
            )
        )
    )
);

__on_player_uses_item(p, it, h) -> (
    if(is_pardon_scroll(it),
        if(!is_judge(p),
            display_title(p, 'actionbar', format('#FF5555 Завет Помилования доступен только Судьям'), 0, 25, 5);
            return('cancel')
        );
        open_pardon_menu(p);
        return('cancel')
    );
    if(!is_hammer(it), return());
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
    spawn_blood([tp:0, tp:1 + 1.0, tp:2], 1.5);
    sound('entity.player.attack.crit', tp, 1.4, 0.7, 'player');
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
            particle('dust{color:[0.9,0.05,0.05],scale:1.1}', [c:0 - cos(ang)*rad, c:1 + (k/35)*2.0, c:2 - sin(ang)*rad], 2, 0.05, 0.05, 0.05, 0.01);
            particle('totem_of_undying', [c:0, c:1 + 1.2, c:2], 3, 0.4, 0.6, 0.4, 0.05)
        ))
    );

    schedule(36, _(outer(target), outer(tname)) -> (
        if(!target, return());
        c = pos(target);
        spawn('lightning_bolt', c, '{effect:1b}');
        particle('flash', [c:0, c:1 + 1.0, c:2], 1, 0, 0, 0, 0);
        sound('entity.player.levelup', c, 1.5, 0.8, 'player');
        spawn_blood([c:0, c:1 + 1.0, c:2], 1.8);
        give_hammer_to(tname);
        give_pardon_to(tname);
        give_book_to(tname);
        display_title(target, 'title', format('#FFD166 ВЫ ПОСВЯЩЕНЫ В СУДЬИ'), 10, 50, 15);
        display_title(target, 'subtitle', format('#CCCCCC Прочтите Кодекс Судьи в инвентаре'), 10, 50, 15);
        run('tellraw @a ["",{"text":"[ПРАВОСУДИЕ] ","color":"#FFD166"},{"text":"Игрок ","color":"#CCCCCC"},{"text":"' + tname + '","color":"#FFFFFF"},{"text":" прошёл кровавое просвещение и стал новым Судьёй!","color":"#CCCCCC"}]')
    ))
);

anim_ban_pillars(target, tp) -> (
    cols = [];
    loop(6, i = _;
        ang = i * 60;
        px = tp:0 + cos(ang) * 2.8;
        pz = tp:2 + sin(ang) * 2.8;
        bd = spawn('block_display', [px - 0.35, tp:1 - 2.0, pz - 0.35], '{block_state:{Name:"minecraft:magma_block"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.7f,3.2f,0.7f]}}');
        if(bd, cols += [bd, ang])
    );
    loop(60, st = _;
        schedule(st, _(outer(target), outer(cols), outer(st)) -> (
            if(!target, return());
            c = pos(target);
            r = max(0.5, 2.8 - (st / 60) * 2.3);
            y_off = if(15 > st, -2.0 + (st / 15) * 2.0, 0.0);
            for(cols, item = _;
                bd = item:0;
                ang = item:1 + st * 4;
                if(bd && !bd~'removed',
                    modify(bd, 'pos', [c:0 + cos(ang)*r - 0.35, c:1 + y_off, c:2 + sin(ang)*r - 0.35])
                )
            );
            particle('flame', [c:0, c:1 + 0.8, c:2], 4, r * 0.4, 0.5, r * 0.4, 0.02)
        ))
    );
    schedule(61, _(outer(cols)) -> for(cols, if(_:0 && !_:0~'removed', modify(_:0, 'remove'))))
);

anim_ban_spear(target, tp) -> (
    spear = spawn('item_display', [tp:0, tp:1 + 11.0, tp:2], '{item:{id:"minecraft:trident",count:1},transformation:{left_rotation:[0f,0f,1f,0f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.4f,2.4f,2.4f]}}');
    loop(60, st = _;
        schedule(st, _(outer(target), outer(spear), outer(st)) -> (
            if(!target || !spear || spear~'removed', return());
            c = pos(target);
            if(45 > st,
                hover_y = c:1 + 8.0 + sin(st * 15) * 0.4;
                modify(spear, 'pos', [c:0, hover_y, c:2]);
                particle('end_rod', [c:0, hover_y - 1.0, c:2], 2, 0.2, 0.2, 0.2, 0.01),
                prog = (st - 45) / 15;
                cur_y = (c:1 + 8.0) - prog * 7.5;
                modify(spear, 'pos', [c:0, cur_y, c:2]);
                particle('flame', [c:0, cur_y + 1.0, c:2], 5, 0.15, 0.3, 0.15, 0.03)
            )
        ))
    );
    schedule(61, _(outer(spear)) -> if(spear && !spear~'removed', modify(spear, 'remove')))
);
anim_perm_walls(target, tp) -> (
    w1 = spawn('block_display', [tp:0 - 4.0, tp:1 - 0.5, tp:2 - 1.8], '{block_state:{Name:"minecraft:crying_obsidian"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.8f,3.6f,3.6f]}}');
    w2 = spawn('block_display', [tp:0 + 3.2, tp:1 - 0.5, tp:2 - 1.8], '{block_state:{Name:"minecraft:crying_obsidian"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.8f,3.6f,3.6f]}}');
    sound('block.piston.extend', tp, 1.5, 0.5, 'player');
    loop(60, st = _;
        schedule(st, _(outer(target), outer(w1), outer(w2), outer(st)) -> (
            if(!target, return());
            c = pos(target);
            dist = max(0.35, 3.6 - (st / 60) * 3.25);
            if(w1 && !w1~'removed', modify(w1, 'pos', [c:0 - dist - 0.4, c:1 - 0.3, c:2 - 1.8]));
            if(w2 && !w2~'removed', modify(w2, 'pos', [c:0 + dist - 0.4, c:1 - 0.3, c:2 - 1.8]));
            particle('crimson_spore', [c:0, c:1 + 1.2, c:2], 8, 0.5, 0.6, 0.5, 0.04);
            if(st % 15 == 0,
                sound('block.anvil.land', c, 0.8, 0.6 + st * 0.01, 'player');
                spawn('lightning_bolt', [c:0 + (rand(5) - 2.5), c:1, c:2 + (rand(5) - 2.5)], '{effect:1b}')
            )
        ))
    );
    schedule(61, _(outer(w1), outer(w2)) -> (
        if(w1 && !w1~'removed', modify(w1, 'remove'));
        if(w2 && !w2~'removed', modify(w2, 'remove'))
    ))
);

anim_perm_blades(target, tp) -> (
    blades = [];
    loop(4, i = _;
        ang = i * 90;
        b = spawn('item_display', [tp:0 + cos(ang)*3.5, tp:1 + 2.5, tp:2 + sin(ang)*3.5], '{item:{id:"minecraft:netherite_sword",count:1},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.0f,2.0f,2.0f]}}');
        if(b, blades += [b, ang])
    );
    loop(60, st = _;
        schedule(st, _(outer(target), outer(blades), outer(st)) -> (
            if(!target, return());
            c = pos(target);
            r = if(42 > st, 3.2, max(0.2, 3.2 - ((st - 42) / 18) * 3.0));
            h = if(42 > st, 2.2 - (st / 42) * 1.0, 1.2);
            for(blades, item = _;
                b = item:0;
                ang = item:1 + st * 14;
                if(b && !b~'removed',
                    modify(b, 'pos', [c:0 + cos(ang)*r, c:1 + h, c:2 + sin(ang)*r]);
                    modify(b, 'yaw', ang + 90)
                )
            );
            particle('soul_fire_flame', [c:0, c:1 + 0.5, c:2], 5, r * 0.5, 0.3, r * 0.5, 0.02);
            if(st % 20 == 0,
                spawn('lightning_bolt', c, '{effect:1b}')
            )
        ))
    );
    schedule(61, _(outer(blades)) -> for(blades, if(_:0 && !_:0~'removed', modify(_:0, 'remove'))))
);

execute_punishment(judge, target, cfg) -> (
    tname = target~'name';
    mode = cfg:'mode';
    t_str = cfg:'time';
    reason = cfg:'reason';

    if(mode == 0,
        tp = pos(target);
        sound('block.anvil.land', tp, 1.0, 1.4, 'player');
        particle('flame', [tp:0, tp:1 + 1.0, tp:2], 20, 0.4, 0.5, 0.4, 0.05);
        display_title(target, 'title', format('#FFD166 ПРЕДУПРЕЖДЕНИЕ'), 5, 45, 10);
        display_title(target, 'subtitle', format('#FFFFFF ' + reason), 5, 45, 10);
        run('warn ' + tname + ' ' + reason);
        return()
    );

    if(mode == 1,
        tp = pos(target);
        sound('entity.elder_guardian.curse', tp, 1.0, 1.3, 'player');
        particle('squid_ink', [tp:0, tp:1 + 1.4, tp:2], 25, 0.3, 0.3, 0.3, 0.03);
        display_title(target, 'title', format('#90E0EF ВАМ ВЫДАН МУТ (' + t_str + ')'), 5, 45, 10);
        display_title(target, 'subtitle', format('#FFFFFF ' + reason), 5, 45, 10);
        run('mute ' + tname + ' ' + t_str + ' ' + reason);
        return()
    );

    if(mode == 2,
        tp = pos(target);
        sound('entity.generic.explode', tp, 1.2, 1.2, 'player');
        particle('cloud', [tp:0, tp:1 + 1.0, tp:2], 35, 0.5, 0.6, 0.5, 0.15);
        modify(target, 'motion', [0, 1.8, 0]);
        spawn_blood([tp:0, tp:1 + 1.0, tp:2], 1.2);
        schedule(10, _(outer(tname)) -> (
            run('kick ' + tname)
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
    spawn_blood([tp:0, tp:1 + 1.0, tp:2], 1.0);

    if(is_perm,
        run('shake at ' + floor(tp:0) + ' ' + floor(tp:1) + ' ' + floor(tp:2) + ' 40 0.85 65 2');
        display_title(target, 'title', format('#FF2A55 ВЕЧНОЕ ИЗГНАНИЕ'), 5, 60, 10);
        display_title(target, 'subtitle', format('#FFFFFF ' + reason), 5, 60, 10);
        if(rand(2) == 0, anim_perm_walls(target, tp), anim_perm_blades(target, tp)),
        run('shake at ' + floor(tp:0) + ' ' + floor(tp:1) + ' ' + floor(tp:2) + ' 25 0.45 55 2');
        display_title(target, 'title', format('#E76F51 ПРИГОВОР: БАН (' + t_str + ')'), 5, 55, 10);
        display_title(target, 'subtitle', format('#FFFFFF ' + reason), 5, 55, 10);
        if(rand(2) == 0, anim_ban_pillars(target, tp), anim_ban_spear(target, tp))
    );

    schedule(62, _(outer(target), outer(tname), outer(t_str), outer(reason), outer(is_perm)) -> (
        delete(global_executing, tname);
        if(target,
            fc = pos(target);
            spawn('lightning_bolt', fc, '{effect:1b}');
            if(is_perm,
                particle('explosion_emitter', fc, 2, 0.5, 0.5, 0.5, 0);
                particle('sonic_boom', [fc:0, fc:1 + 1.0, fc:2], 1, 0, 0, 0, 0);
                sound('entity.warden.sonic_boom', fc, 2.0, 0.5, 'player');
                sound('entity.dragon_fireball.explode', fc, 2.0, 0.5, 'player');
                spawn_blood([fc:0, fc:1 + 1.0, fc:2], 2.5),
                particle('explosion', [fc:0, fc:1 + 1.0, fc:2], 8, 0.4, 0.4, 0.4, 0.05);
                sound('entity.generic.explode', fc, 1.5, 0.7, 'player');
                spawn_blood([fc:0, fc:1 + 1.0, fc:2], 1.6)
            )
        );
        if(is_perm || t_str == 'perm',
            run('ban ' + tname + ' ' + reason),
            run('ban ' + tname + ' ' + t_str + ' ' + reason)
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

    if(is_hammer(it),
        if(!is_judge(p),
            display_title(p, 'actionbar', format('#FF5555 Вы не Судья'), 0, 25, 5);
            return('cancel')
        );
        if(e~'permission_level' >= 2,
            sound('block.anvil.land', pos(p), 0.7, 0.5, 'player');
            display_title(p, 'actionbar', format('#FF5555 Нельзя применить Молот Правосудия против Оператора'), 0, 30, 5);
            return('cancel')
        );
        cfg = get_cfg(p);
        execute_punishment(p, e, cfg);
        return('cancel')
    )
);
