__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'give' -> 'cmd_give',
        'black' -> 'cmd_black',
        'color <r> <g> <b>' -> 'cmd_color',
        'preset <name>' -> 'cmd_preset',
        'off' -> 'cmd_off'
    },
    'arguments' -> {
        'r' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0},
        'g' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0},
        'b' -> {'type' -> 'float', 'min' -> 0.0, 'max' -> 1.0},
        'name' -> {'type' -> 'string', 'suggest' -> ['black', 'white', 'red', 'crimson', 'cyan', 'blue', 'purple', 'green', 'orange', 'pink']}
    },
    'command_permission' -> 'ops'
};

global_ghost_active = {};
global_ghost_colors = {};
global_last_toggle = {};

get_preset(name) -> (
    nm = lower(name);
    if(nm == 'black', [0.02, 0.02, 0.02],
       nm == 'white', [0.95, 0.95, 0.95],
       nm == 'red', [1.0, 0.05, 0.05],
       nm == 'crimson', [0.7, 0.02, 0.08],
       nm == 'cyan', [0.05, 0.9, 1.0],
       nm == 'blue', [0.1, 0.2, 1.0],
       nm == 'purple', [0.65, 0.1, 1.0],
       nm == 'green', [0.1, 1.0, 0.2],
       nm == 'orange', [1.0, 0.45, 0.05],
       nm == 'pink', [1.0, 0.3, 0.75],
       [0.02, 0.02, 0.02])
);

is_ghost_stick(it) -> (
    if(!it || !it:2, return(false));
    cd = it:2:'components':'minecraft:custom_data';
    if(!cd, return(false));
    cd:'ghost_toggle' == 1
);

give_stick(p) -> (
    run('give ' + p~'name' + ' minecraft:stick[minecraft:custom_name={text:"Переключатель Дыма",color:"#AA00FF",italic:false},minecraft:lore=[{text:"ПКМ — окутаться дымом",color:"gray",italic:true}],minecraft:custom_data={ghost_toggle:1b}] 1');
);

draw_ghost_ball(c, col, t) -> (
    r = col:0;
    g = col:1;
    b = col:2;
    is_black = (r < 0.1 && g < 0.1 && b < 0.1);
    rad = 0.62 + sin(t * 0.25) * 0.05;
    loop(22, i = _;
        y = 1.0 - (i / 21.0) * 2.0;
        r_y = sqrt(max(0.0, 1.0 - y * y));
        theta = i * 137.508 + t * 0.6;
        px = c:0 + cos(theta) * r_y * rad;
        py = c:1 + y * rad;
        pz = c:2 + sin(theta) * r_y * rad;
        particle('dust{color:[' + r + ',' + g + ',' + b + '],scale:2.4}', [px, py, pz], 1, 0, 0, 0, 0);
    );
    if(is_black, (
        particle('squid_ink', c, 3, 0.3, 0.45, 0.3, 0.02);
        particle('smoke', c, 4, 0.35, 0.45, 0.35, 0.015);
        particle('large_smoke', c, 1, 0.25, 0.3, 0.25, 0.01);
    ), (
        ir = min(1.0, r + 0.3);
        ig = min(1.0, g + 0.3);
        ib = min(1.0, b + 0.3);
        loop(8, i = _;
            y = 1.0 - (i / 7.0) * 2.0;
            r_y = sqrt(max(0.0, 1.0 - y * y));
            theta = i * 137.508 - t * 0.9;
            px = c:0 + cos(theta) * r_y * (rad * 0.55);
            py = c:1 + y * (rad * 0.55);
            pz = c:2 + sin(theta) * r_y * (rad * 0.55);
            particle('dust{color:[' + ir + ',' + ig + ',' + ib + '],scale:1.6}', [px, py, pz], 1, 0, 0, 0, 0);
        );
    ));
);

toggle_ghost(p) -> (
    pname = p~'name';
    now_active = !has(global_ghost_active, pname);
    if(now_active, (
        global_ghost_active:pname = true;
        modify(p, 'effect', 'invisibility', 40, 0, false, false);
        sound('entity.enderman.teleport', pos(p), 1.0, 0.5, 'player');
        particle('squid_ink', pos(p), 20, 0.5, 0.8, 0.5, 0.05);
    ), (
        delete(global_ghost_active, pname);
        modify(p, 'effect', 'invisibility', 0);
        sound('entity.enderman.teleport', pos(p), 1.0, 1.5, 'player');
        particle('smoke', pos(p), 20, 0.5, 0.8, 0.5, 0.05);
    ));
);

try_toggle(p) -> (
    t = tick_time();
    pname = p~'name';
    if(has(global_last_toggle, pname) && t - global_last_toggle:pname < 5, return());
    global_last_toggle:pname = t;
    toggle_ghost(p);
);

cmd_give() -> (
    p = player();
    if(!p, return());
    give_stick(p);
);

cmd_black() -> (
    p = player();
    if(!p, return());
    global_ghost_colors:p~'name' = [0.02, 0.02, 0.02];
    give_stick(p);
);

cmd_color(r, g, b) -> (
    p = player();
    if(!p, return());
    global_ghost_colors:p~'name' = [r, g, b];
    give_stick(p);
);

cmd_preset(name) -> (
    p = player();
    if(!p, return());
    global_ghost_colors:p~'name' = get_preset(name);
    give_stick(p);
);

cmd_off() -> (
    for(pairs(copy(global_ghost_active)), pair = _;
        pname = pair:0;
        p = player(pname);
        if(p, modify(p, 'effect', 'invisibility', 0));
        delete(global_ghost_active, pname);
    );
);

__on_tick() -> (
    t = tick_time();
    if(t % 2 != 0 || length(global_ghost_active) == 0, return());
    for(pairs(copy(global_ghost_active)), pair = _;
        pname = pair:0;
        p = player(pname);
        if(!p || p~'removed' || !pair:1, (
            delete(global_ghost_active, pname);
        ), (
            modify(p, 'effect', 'invisibility', 20, 0, false, false);
            c = pos(p);
            col = if(has(global_ghost_colors, pname), global_ghost_colors:pname, [0.02, 0.02, 0.02]);
            draw_ghost_ball([c:0, c:1 + 1.0, c:2], col, t);
        ));
    );
);

__on_player_uses_item(p, it, h) -> (
    if(is_ghost_stick(it), (
        try_toggle(p);
        return('cancel');
    ));
);

__on_player_right_clicks_block(p, it, b, f, hv, h) -> (
    if(is_ghost_stick(it), (
        try_toggle(p);
        return('cancel');
    ));
);
