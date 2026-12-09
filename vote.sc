__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'start <sec> <raw_data>' -> 'start_vote',
        'pick <idx>' -> 'cast_vote',
        'stop' -> 'end_vote'
    },
    'arguments' -> {
        'sec' -> {'type' -> 'int', 'min' -> 10, 'max' -> 3600, 'suggest' -> [30, 60, 120]},
        'raw_data' -> {'type' -> 'text'},
        'idx' -> {'type' -> 'int', 'min' -> 1, 'max' -> 10}
    }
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
    if(global_vote != null, if(p, print(p, format('r Голосование уже идёт.'))); return());
    
    parts = split('\\|', raw_data);
    if(length(parts) < 3, if(p, print(p, format('r Формат: /vote start <сек> Вопрос | Вариант 1 | Вариант 2'))); return());
    
    question = trim(parts:0);
    options = [];
    for(slice(parts, 1), opt = trim(_); if(opt != '', options += opt));
    if(length(options) < 2, if(p, print(p, format('r Нужно минимум 2 варианта.'))); return());

    vid = tick_time();
    global_vote = {'id' -> vid, 'q' -> question, 'opts' -> options, 'votes' -> {}};

    for(player('all'), pl = _;
        sound('block.note_block.pling', pos(pl), 0.8, 1.4, 'player');
        print(pl, format('e [Голосование] ', 'w ' + question, '#888888  (' + sec + 'с)'));
        loop(length(options), i = _;
            idx = i + 1;
            print(pl, format('a [' + idx + '] ', 'w ' + options:i, '!/vote pick ' + idx, '^w Нажми, чтобы выбрать'))
        )
    );

    schedule(sec * 20, _(outer(vid)) -> if(global_vote != null && global_vote:'id' == vid, finish_vote()))
);

cast_vote(idx) -> (
    p = player();
    if(!p || global_vote == null, return());
    opts = global_vote:'opts';
    if(idx < 1 || idx > length(opts), return());
    global_vote:'votes':(p~'name') = idx;
    sound('entity.experience_orb.pickup', pos(p), 0.6, 1.3, 'player');
    print(p, format('a Голос учтён: ', 'w ' + opts:(idx - 1)))
);

end_vote() -> (
    p = player();
    if(p && p~'permission_level' < 2, return());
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
        print(pl, format('e [Итоги] ', 'w ' + v:'q'));
        loop(length(opts), i = _;
            cnt = counts:i;
            pct = if(total > 0, round(cnt * 100 / total), 0);
            bars = floor(pct / 10);
            print(pl, format(
                'w ' + opts:i + ': ',
                'a ' + '▮' * bars,
                '#555555 ' + '▯' * (10 - bars),
                'e  ' + cnt + ' (' + pct + '%)'
            ))
        )
    )
);
