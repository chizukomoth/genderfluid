__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'start <sec> <raw_data>' -> 'start_vote',
        'pick <idx>' -> 'cast_vote',
        'status' -> 'vote_status',
        'stop' -> 'end_vote'
    },
    'arguments' -> {
        'sec' -> {'type' -> 'int', 'min' -> 10, 'max' -> 3600, 'suggest' -> [30, 60, 120]},
        'raw_data' -> {'type' -> 'text'},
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

esc(s) -> (
    replace(replace(s, '\\\\', '\\\\\\\\'), '"', '\\\\"')
);

start_vote(sec, raw_data) -> (
    p = player();
    if(p && p~'permission_level' < 2, print(p, format('r Нет прав для запуска опроса.')); return());
    if(global_vote != null, if(p, print(p, format('r Опрос уже идёт. Введи /vote stop'))); return());
    
    parts = split('\\|', raw_data);
    question = trim(parts:0);
    if(question == '', if(p, print(p, format('r Напиши вопрос опроса.'))); return());
    
    options = [];
    if(length(parts) == 1,
        options = ['Да', 'Нет'],
        for(slice(parts, 1), opt = trim(_); if(opt != '', options += opt))
    );
    if(length(options) < 2, if(p, print(p, format('r Нужно минимум 2 варианта ответа.'))); return());

    author = if(p, p~'name', 'Server');
    vid = tick_time();
    global_vote = {
        'id' -> vid,
        'author' -> author,
        'q' -> question,
        'opts' -> options,
        'votes' -> {},
        'end' -> vid + sec * 20
    };

    for(player('all'), pl = _;
        nm = pl~'name';
        sound('block.note_block.pling', pos(pl), 0.8, 1.4, 'player');
        print(pl, '');
        if(author != 'Server',
            run('tellraw ' + nm + ' [{"text":"ОПРОС ","color":"#FFAA00","bold":true},{"object":"player","player":{"name":"' + author + '"},"hat":true},{"text":" ' + author + ' ","color":"#FFE066"},{"text":"(' + sec + 'с)","color":"#888888"}]'),
            run('tellraw ' + nm + ' [{"text":"ОПРОС ","color":"#FFAA00","bold":true},{"text":"(' + sec + 'с)","color":"#888888"}]')
        );
        run('tellraw ' + nm + ' [{"text":"Вопрос: ","color":"#AAAAAA"},{"text":"' + esc(question) + '","color":"#FFFFFF","bold":true}]');
        loop(length(options), i = _;
            idx = i + 1;
            opt_txt = esc(options:i);
            run('tellraw ' + nm + ' [{"text":"  [ ' + idx + '. ' + opt_txt + ' ] ","color":"#55FF55","bold":true,"click_event":{"action":"run_command","command":"/vote pick ' + idx + '"},"hover_event":{"action":"show_text","value":{"text":"Нажми, чтобы выбрать вариант №' + idx + '","color":"#55FF55"}}},{"text":"◀ нажми","color":"#666666"}]')
        );
        print(pl, '')
    );

    vote_tick(vid);
    schedule(sec * 20, _(outer(vid)) -> if(global_vote != null && global_vote:'id' == vid, finish_vote()))
);

vote_tick(vid) -> (
    if(global_vote == null || global_vote:'id' != vid, return());
    rem = ceil((global_vote:'end' - tick_time()) / 20);
    if(rem > 0,
        for(player('all'), pl = _;
            if(!has(global_vote:'votes', pl~'name'),
                display_title(pl, 'actionbar', format('e Опрос: ', 'w ' + global_vote:'q', '#888888  [' + rem + 'с]'), 0, 25, 0)
            )
        );
        schedule(20, 'vote_tick', vid)
    )
);

cast_vote(idx) -> (
    p = player();
    if(!p || global_vote == null, return());
    opts = global_vote:'opts';
    if(idx < 1 || idx > length(opts), return());
    n = p~'name';
    prev = global_vote:'votes':n;
    global_vote:'votes':n = idx;
    sound('entity.experience_orb.pickup', pos(p), 0.6, 1.3, 'player');
    display_title(p, 'actionbar', format('a Твой выбор: ', 'w ' + opts:(idx - 1)), 0, 30, 5);
    if(prev == idx,
        print(p, format('#888888 Ты уже выбрал: ', 'w ' + opts:(idx - 1))),
        print(p, format('a Голос принят: ', 'w ' + opts:(idx - 1)))
    )
);

vote_status() -> (
    p = player();
    if(!p, return());
    if(global_vote == null, print(p, format('#888888 Активных опросов нет.')); return());
    rem = max(0, ceil((global_vote:'end' - tick_time()) / 20));
    print(p, format('e Опрос: ', 'w ' + global_vote:'q', '#888888  (осталось ' + rem + 'с, голосов: ' + length(global_vote:'votes') + ')'))
);

end_vote() -> (
    p = player();
    if(p && p~'permission_level' < 2, print(p, format('r Нет прав.')); return());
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
    max_cnt = max(counts);
    author = v:'author';

    for(player('all'), pl = _;
        nm = pl~'name';
        sound('entity.player.levelup', pos(pl), 0.6, 1.2, 'player');
        print(pl, '');
        if(author != 'Server',
            run('tellraw ' + nm + ' [{"text":"ИТОГИ ОПРОСА ","color":"#FFAA00","bold":true},{"object":"player","player":{"name":"' + author + '"},"hat":true},{"text":" ' + author + ' ","color":"#FFE066"},{"text":"(голосов: ' + total + ')","color":"#888888"}]'),
            run('tellraw ' + nm + ' [{"text":"ИТОГИ ОПРОСА ","color":"#FFAA00","bold":true},{"text":"(голосов: ' + total + ')","color":"#888888"}]')
        );
        print(pl, format('w Вопрос: ', 'y ' + v:'q'));
        loop(length(opts), i = _;
            cnt = counts:i;
            pct = if(total > 0, round(cnt * 100 / total), 0);
            bars = floor(pct / 10);
            is_win = (total > 0 && cnt == max_cnt);
            print(pl, format(
                (if(is_win, 'e ', 'w ')) + ' ' + opts:i + ': ',
                (if(is_win, 'e ', 'a ')) + '▮' * bars,
                '#555555 ' + '▯' * (10 - bars),
                (if(is_win, 'e  ' + cnt + ' (' + pct + '%) [Лидер]', 'w  ' + cnt + ' (' + pct + '%)'))
            ))
        );
        print(pl, '')
    )
);
