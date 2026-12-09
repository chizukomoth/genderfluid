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
        'idx' -> {'type' -> 'int', 'min' -> 1, 'max' -> 10}
    },
    'command_permission' -> 'all'
};

global_vote = null;

trim(s) -> (
    while(length(s) > 0 && slice(s, 0, 1) == ' ', s = slice(s, 1));
    while(length(s) > 0 && slice(s, length(s) - 1) == ' ', s = slice(s, 0, length(s) - 1));
    s
);

start_vote(sec, raw_data) -> (
    p = player();
    if(p && p~'permission_level' < 2, print(p, format('r Нет прав.')); return());
    if(global_vote != null, if(p, print(p, format('r Голосование уже идёт. Введи /vote stop'))); return());
    
    parts = split('\\|', raw_data);
    question = trim(parts:0);
    if(question == '', if(p, print(p, format('r Укажи тему голосования.'))); return());
    
    options = [];
    if(length(parts) == 1,
        options = ['Да', 'Нет'],
        for(slice(parts, 1), opt = trim(_); if(opt != '', options += opt))
    );
    if(length(options) < 2, if(p, print(p, format('r Нужно минимум 2 варианта.'))); return());

    vid = tick_time();
    global_vote = {
        'id' -> vid,
        'q' -> question,
        'opts' -> options,
        'votes' -> {},
        'end' -> vid + sec * 20
    };

    for(player('all'), pl = _;
        sound('block.note_block.pling', pos(pl), 0.8, 1.4, 'player');
        print(pl, '');
        print(pl, format('e Голосование: ', 'w ' + question, '#888888  (' + sec + 'с)'));
        loop(length(options), i = _;
            idx = i + 1;
            print(pl, format(
                'a  [ ' + idx + '. ' + options:i + ' ]',
                '!/vote pick ' + idx,
                '^a Нажми сюда, чтобы выбрать вариант №' + idx
            ))
        );
        print(pl, format('#888888  Нажми на кнопку выше или напиши номер в чат'));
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
                display_title(pl, 'actionbar', format('e Голосование: ', 'w ' + global_vote:'q', '#888888  [' + rem + 'с]'), 0, 25, 0)
            )
        );
        schedule(20, 'vote_tick', vid)
    )
);

register_choice(p, idx) -> (
    if(global_vote == null, return(false));
    opts = global_vote:'opts';
    if(idx < 1 || idx > length(opts), return(false));
    n = p~'name';
    prev = global_vote:'votes':n;
    global_vote:'votes':n = idx;
    sound('entity.experience_orb.pickup', pos(p), 0.6, 1.3, 'player');
    display_title(p, 'actionbar', format('a Выбрано: ', 'w ' + opts:(idx - 1)), 0, 30, 5);
    if(prev == idx,
        print(p, format('#888888 Ты уже выбрал: ', 'w ' + opts:(idx - 1))),
        print(p, format('a Голос учтён: ', 'w ' + opts:(idx - 1)))
    );
    true
);

cast_vote(idx) -> (
    p = player();
    if(p, register_choice(p, idx))
);

__on_player_message(p, msg) -> (
    if(global_vote == null, return());
    clean = trim(msg);
    if(clean ~ '^[1-9]0?$',
        idx = number(clean);
        if(idx >= 1 && idx <= length(global_vote:'opts'),
            register_choice(p, idx);
            return('cancel')
        )
    )
);

vote_status() -> (
    p = player();
    if(!p, return());
    if(global_vote == null, print(p, format('#888888 Активных голосований сейчас нет.')); return());
    rem = max(0, ceil((global_vote:'end' - tick_time()) / 20));
    print(p, format('e Текущее голосование: ', 'w ' + global_vote:'q', '#888888  (осталось ' + rem + 'с, голосов: ' + length(global_vote:'votes') + ')'))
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

    for(player('all'), pl = _;
        sound('entity.player.levelup', pos(pl), 0.6, 1.2, 'player');
        print(pl, '');
        print(pl, format('e Итоги: ', 'w ' + v:'q', '#888888  (голосов: ' + total + ')'));
        loop(length(opts), i = _;
            cnt = counts:i;
            pct = if(total > 0, round(cnt * 100 / total), 0);
            bars = floor(pct / 10);
            print(pl, format(
                'w  ' + opts:i + ': ',
                'a ' + '▮' * bars,
                '#555555 ' + '▯' * (10 - bars),
                'e  ' + cnt + ' (' + pct + '%)'
            ))
        );
        print(pl, '')
    )
);
