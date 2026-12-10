__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'start <sec> <raw_data>' -> 'start_closed',
        'open <sec> <raw_data>' -> 'start_open',
        'add <opt_text>' -> 'add_option',
        'pick <idx>' -> 'cast_vote',
        'status' -> 'vote_status',
        'stop' -> 'end_vote'
    },
    'arguments' -> {
        'sec' -> {'type' -> 'int', 'min' -> 10, 'max' -> 3600, 'suggest' -> [30, 60, 120]},
        'raw_data' -> {'type' -> 'text'},
        'opt_text' -> {'type' -> 'text'},
        'idx' -> {'type' -> 'int', 'min' -> 1, 'max' -> 15}
    },
    'command_permission' -> 'all'
};

global_vote = null;

trim(s) -> (
    while(length(s) > 0 && slice(s, 0, 1) == ' ', s = slice(s, 1));
    while(length(s) > 0 && slice(s, length(s) - 1) == ' ', s = slice(s, 0, length(s) - 1));
    s
);

start_closed(sec, raw_data) -> init_vote(sec, raw_data, false);
start_open(sec, raw_data) -> init_vote(sec, raw_data, true);

init_vote(sec, raw_data, is_open) -> (
    p = player();
    if(p && p~'permission_level' < 2, print(p, format('#FF5555 Нет прав для запуска опроса.')); return());
    if(global_vote != null, if(p, print(p, format('#FF5555 Опрос уже идёт. Введи /vote stop'))); return());
    parts = split('\\|', raw_data);
    question = trim(parts:0);
    if(question == '', if(p, print(p, format('#FF5555 Напиши вопрос опроса.'))); return());
    options = [];
    if(length(parts) == 1,
        options = if(is_open, [], ['Да', 'Нет']),
        for(slice(parts, 1), opt = trim(_); if(opt != '', options += opt))
    );
    if(!is_open && length(options) < 2,
        if(p, print(p, format('#FF5555 Нужно минимум 2 варианта ответа.')));
        return()
    );
    author = if(p, p~'name', 'Server');
    vid = tick_time();
    global_vote = {
        'id' -> vid,
        'author' -> author,
        'q' -> question,
        'opts' -> options,
        'votes' -> {},
        'added_by' -> {},
        'open' -> is_open,
        'end' -> vid + sec * 20
    };
    broadcast_poll(null);
    vote_tick(vid);
    schedule(sec * 20, _(outer(vid)) -> if(global_vote != null && global_vote:'id' == vid, finish_vote()))
);

broadcast_poll(added_info) -> (
    if(global_vote == null, return());
    v = global_vote;
    vid = v:'id';
    author = v:'author';
    opts = copy(v:'opts');
    q = v:'q';
    is_open = v:'open';
    rem = max(1, ceil((v:'end' - tick_time()) / 20));
    for(player('all'), pl = _;
        nm = pl~'name';
        sound('block.note_block.pling', pos(pl), 0.7, 1.2, 'player');
        print(pl, '');
        if(added_info != null,
            print(pl, format('#72EFDD   + ', '#CCCCCC ' + added_info:0 + ' предложил вариант: ', '#FFFFFF ' + added_info:1)),
            if(author != 'Server',
                run('tellraw ' + nm + ' [{"text":"  Опрос от ","color":"#888888"},{"object":"player","player":{"name":"' + author + '"},"hat":true},{"text":" ' + author + ' ","color":"#FFD166"},{"text":"• ' + rem + 'с","color":"#666666"}]'),
                run('tellraw ' + nm + ' [{"text":"  Опрос ","color":"#FFD166"},{"text":"• ' + rem + 'с","color":"#666666"}]')
            )
        );
        print(pl, format('#FFFFFF   ' + q));
        print(pl, '')
    );
    cnt_opts = length(opts);
    if(cnt_opts == 0,
        schedule(6, _(outer(vid), outer(is_open)) -> (
            if(global_vote != null && global_vote:'id' == vid,
                for(player('all'), pl = _;
                    print(pl, format('#777777   Вариантов пока нет — предложи первый'));
                    print(pl, '');
                    print(pl, format('#FFD166   [+ Предложить свой вариант]', '?/vote add ', '^#FFD166 Нажми, чтобы вписать свой вариант ответа'));
                    print(pl, '')
                )
            )
        )),
        loop(cnt_opts, i = _;
            idx = i + 1;
            opt_txt = opts:i;
            schedule(idx * 5, _(outer(vid), outer(idx), outer(opt_txt)) -> (
                if(global_vote != null && global_vote:'id' == vid,
                    for(player('all'), pl = _;
                        sound('block.note_block.hat', pos(pl), 0.4, 1.0 + idx * 0.08, 'player');
                        print(pl, format(
                            '#72EFDD   [' + idx + '] ',
                            '#E0E0E0 ' + opt_txt,
                            '!/vote pick ' + idx,
                            '^#72EFDD Нажми, чтобы выбрать: ' + opt_txt
                        ))
                    )
                )
            ))
        );
        schedule((cnt_opts + 1) * 5, _(outer(vid), outer(is_open), outer(cnt_opts)) -> (
            if(global_vote != null && global_vote:'id' == vid,
                for(player('all'), pl = _;
                    print(pl, '');
                    if(is_open && cnt_opts < 15,
                        print(pl, format('#FFD166   [+ Предложить свой вариант]', '?/vote add ', '^#FFD166 Нажми, чтобы вписать свой вариант ответа')),
                        print(pl, format('#666666   Нажми на нужный вариант выше'))
                    );
                    print(pl, '')
                )
            )
        ))
    )
);
add_option(opt_text) -> (
    p = player();
    if(!p, return());
    if(global_vote == null, print(p, format('#777777 Активного опроса сейчас нет.')); return());
    if(!global_vote:'open', print(p, format('#FF5555 В этом опросе нельзя предлагать свои варианты.')); return());
    opts = global_vote:'opts';
    if(length(opts) >= 15, print(p, format('#FF5555 Достигнут лимит вариантов (15).')); return());
    n = p~'name';
    user_cnt = global_vote:'added_by':n || 0;
    if(user_cnt >= 2 && p~'permission_level' < 2,
        print(p, format('#FF5555 Ты уже предложил максимум (2 варианта).'));
        return()
    );
    clean = trim(opt_text);
    if(clean == '' || length(clean) > 45,
        print(p, format('#FF5555 Вариант должен быть от 1 до 45 символов.'));
        return()
    );
    for(opts, existing = _;
        if(lower(existing) == lower(clean),
            print(p, format('#FF5555 Такой вариант уже есть в списке.'));
            return()
        )
    );
    global_vote:'opts' += clean;
    global_vote:'added_by':n = user_cnt + 1;
    broadcast_poll([n, clean])
);

vote_tick(vid) -> (
    if(global_vote == null || global_vote:'id' != vid, return());
    rem = ceil((global_vote:'end' - tick_time()) / 20);
    if(rem > 0,
        for(player('all'), pl = _;
            if(!has(global_vote:'votes', pl~'name'),
                display_title(pl, 'actionbar', format('#FFD166 Опрос: ', '#E0E0E0 ' + global_vote:'q', '#777777  • ' + rem + 'с'), 0, 25, 0)
            )
        );
        schedule(20, 'vote_tick', vid)
    )
);

cast_vote(idx) -> (
    p = player();
    if(!p, return());
    if(global_vote == null, print(p, format('#777777 Активного опроса сейчас нет.')); return());
    opts = global_vote:'opts';
    if(idx < 1 || idx > length(opts), print(p, format('#FF5555 Нет такого варианта.')); return());
    n = p~'name';
    prev = global_vote:'votes':n;
    global_vote:'votes':n = idx;
    sound('entity.experience_orb.pickup', pos(p), 0.5, 1.3, 'player');
    display_title(p, 'actionbar', format('#72EFDD Выбрано: ', '#FFFFFF ' + opts:(idx - 1)), 0, 30, 5);
    if(prev == idx,
        print(p, format('#777777   Ты уже выбрал: ', '#E0E0E0 ' + opts:(idx - 1))),
        print(p, format('#72EFDD   Голос учтён: ', '#FFFFFF ' + opts:(idx - 1)))
    )
);

vote_status() -> (
    p = player();
    if(!p, return());
    if(global_vote == null, print(p, format('#777777 Активных опросов нет.')); return());
    rem = max(0, ceil((global_vote:'end' - tick_time()) / 20));
    print(p, format('#FFD166   Опрос: ', '#FFFFFF ' + global_vote:'q', '#777777  • осталось ' + rem + 'с, голосов: ' + length(global_vote:'votes')))
);

end_vote() -> (
    p = player();
    if(p && p~'permission_level' < 2, print(p, format('#FF5555 Нет прав.')); return());
    if(global_vote != null, finish_vote())
);

finish_vote() -> (
    if(global_vote == null, return());
    v = global_vote;
    global_vote = null;
    opts = v:'opts';
    votes = v:'votes';
    total = length(votes);
    counts = map(range(length(opts)), 0);
    for(values(votes), counts:(_ - 1) += 1);
    max_cnt = if(length(counts) > 0, max(counts), 0);
    author = v:'author';
    q = v:'q';
    for(player('all'), pl = _;
        nm = pl~'name';
        sound('block.note_block.bass', pos(pl), 0.7, 1.0, 'player');
        print(pl, '');
        if(author != 'Server',
            run('tellraw ' + nm + ' [{"text":"  Итоги опроса от ","color":"#888888"},{"object":"player","player":{"name":"' + author + '"},"hat":true},{"text":" ' + author + ' ","color":"#FFD166"},{"text":"• голосов: ' + total + '","color":"#666666"}]'),
            run('tellraw ' + nm + ' [{"text":"  Итоги опроса ","color":"#FFD166"},{"text":"• голосов: ' + total + '","color":"#666666"}]')
        );
        print(pl, format('#FFFFFF   ' + q));
        print(pl, '')
    );
    if(length(opts) == 0,
        schedule(10, _() -> (
            for(player('all'), pl = _;
                print(pl, format('#777777   Ни один вариант не был предложен.'));
                print(pl, '')
            )
        )),
        sorted = sort_key(map(range(length(opts)), [counts:_, opts:_]), _:0);
        n_res = length(sorted);
        loop(n_res, step = _;
            item = sorted:step;
            cnt = item:0;
            opt_name = item:1;
            is_last = (step == n_res - 1);
            delay = (step + 1) * 12 + (if(is_last && n_res > 1, 10, 0));
            schedule(delay, _(outer(cnt), outer(opt_name), outer(total), outer(max_cnt), outer(is_last)) -> (
                pct = if(total > 0, floor(cnt * 100 / total + 0.5), 0);
                bars = floor(pct / 10);
                is_win = (total > 0 && cnt == max_cnt);
                for(player('all'), pl = _;
                    if(is_last && is_win,
                        sound('entity.player.levelup', pos(pl), 0.6, 1.2, 'player'),
                        sound('block.note_block.pling', pos(pl), 0.5, 0.8 + (pct / 100) * 0.8, 'player')
                    );
                    print(pl, format(
                        (if(is_win, '#FFD166   ', '#AAAAAA   ')) + opt_name + '  ',
                        (if(is_win, '#FFD166 ', '#72EFDD ')) + '▮' * bars,
                        '#3A3A3A ' + '▯' * (10 - bars),
                        (if(is_win, '#FFD166   ' + cnt + ' (' + pct + '%)', '#777777   ' + cnt + ' (' + pct + '%)'))
                    ));
                    if(is_last, print(pl, ''))
                )
            ))
        )
    )
);
