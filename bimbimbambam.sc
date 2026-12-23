// ❄ Ледяная Мина
// /iceboom pos_a | pos_b | trigger | info | arm | preview | rollback | reset

__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'pos_a' -> 'cmd_pos1',
        'pos_b' -> 'cmd_pos2',
        'info'  -> 'cmd_info',
        'arm'   -> 'cmd_arm',
        'preview' -> 'cmd_preview',
        'rollback' -> 'cmd_rollback',
        'trigger' -> 'cmd_trigger',
        'reset' -> 'cmd_reset'
    },
    'command_permission' -> 'ops'
};

// ===== настройки =====
global_max_blocks = 25000;   // максимум блоков в зоне
global_max_debris = 900;    // максимум летящих блоков (защита от лагов)
global_fuse = 1600;         // 80 секунд до начала взрывной фазы
global_blast_duration = 6000; // 5 минут взрывной фазы (20 тиков = 1 сек)
global_blast_waves = 100;     // 100 волн, каждая через 3 секунды
global_blast_interval = 60;  // интервал между волнами в тиках
global_place_debris = false; // true = осколки остаются лежать после падения
global_knockback = true;    // отбрасывать и замораживать тех, кто рядом
global_ragged = 2;          // рваные края: на сколько блоков взрыв может выйти за зону (0 = выкл)
global_spikes = 22;         // сколько ледяных шипов вырастает после взрыва (0 = выкл)

global_trigger = null;      // блок-детонатор
global_trigger_dim = null;
global_powered = false;

global_busy = false;          // активен отсчёт или взрывная фаза
global_preview_active = false;
global_preview_snapshot = []; // сохранённые блоки для отката превью

// убираем боссбар, оставшийся от старой версии
if(bossbar() ~ 'icemine:timer', run('bossbar remove icemine:timer'));

global_c1 = null;
global_c2 = null;
global_armed = false;
global_run = 0;             // номер запуска, чтобы старые таймеры не срабатывали

// ===== общее =====
_prefix() -> 'bc ❄ [Ледяная Мина] ';

_all(text) -> print(player('all'), format(_prefix(), text));

_bounds() -> (
    a = global_c1;
    b = global_c2;
    [min(a:0, b:0), min(a:1, b:1), min(a:2, b:2),
     max(a:0, b:0), max(a:1, b:1), max(a:2, b:2)]
);

_volume() -> (
    [x1, y1, z1, x2, y2, z2] = _bounds();
    (x2 - x1 + 1) * (y2 - y1 + 1) * (z2 - z1 + 1)
);

_center() -> (
    [x1, y1, z1, x2, y2, z2] = _bounds();
    [(x1 + x2 + 1) / 2, (y1 + y2 + 1) / 2, (z1 + z2 + 1) / 2]
);

// радиус круга вокруг зоны
_radius() -> (
    [x1, y1, z1, x2, y2, z2] = _bounds();
    max(x2 - x1, z2 - z1) / 2 + 2.5
);

// светящиеся рёбра выделенной зоны
_outline(effect) -> (
    [x1, y1, z1, x2, y2, z2] = _bounds();
    x2 += 1; y2 += 1; z2 += 1;
    for([y1, y2], y = _; for([z1, z2], z = _;
        loop((x2 - x1) * 2 + 1, particle(effect, [x1 + _ / 2, y, z], 1, 0, 0))
    ));
    for([x1, x2], x = _; for([z1, z2], z = _;
        loop((y2 - y1) * 2 + 1, particle(effect, [x, y1 + _ / 2, z], 1, 0, 0))
    ));
    for([x1, x2], x = _; for([y1, y2], y = _;
        loop((z2 - z1) * 2 + 1, particle(effect, [x, y, z1 + _ / 2], 1, 0, 0))
    ));
);

_ring(c, r, y, effect, points) -> (
    loop(points,
        a = _ * 360 / points;
        particle(effect, [c:0 + cos(a) * r, y, c:2 + sin(a) * r], 1, 0.05, 0)
    )
);

// ===== команды =====
_set_point(n) -> (
    p = player();
    if(!p, return());
    if(global_busy, print(p, format('r Нельзя менять область во время активного процесса. Сначала /iceboom reset')); return());
    pos = map(query(p, 'pos'), floor(_));
    if(n == 1, global_c1 = pos, global_c2 = pos);
    print(p, format(_prefix(), str('w Угол %d: ', n), 'c ' + pos));
    particle('end_rod', pos + [0, 0, 0], 30, 0.4, 0.05);
    sound('block.amethyst_block.chime', pos, 1.5, 1.2, 'player');
    if(global_c1 && global_c2, _outline('dust{color:[0.4,0.9,1.0],scale:1.0}'));
);

cmd_pos1() -> _set_point(1);
cmd_pos2() -> _set_point(2);

cmd_info() -> (
    p = player();
    if(!p, return());
    print(p, format(_prefix()));
    print(p, format('g   Угол 1: ', 'w ' + global_c1));
    print(p, format('g   Угол 2: ', 'w ' + global_c2));
    if(global_c1 && global_c2,
        print(p, format('g   Блоков в зоне: ', 'w ' + _volume()));
        _outline('dust{color:[0.4,0.9,1.0],scale:1.0}')
    );
    print(p, format('g   Статус: ', if(global_preview_active, 'y ПРЕВЬЮ', global_busy, 'r АКТИВНО', global_armed, 'r ЗАМИНИРОВАНО', 'l Готово')));
    print(p, format('g   Отсчёт: ', 'w 1:20'));
    print(p, format('g   Взрывная фаза: ', 'w 5:00'));
);

// возвращает текст ошибки или null, если всё готово
_arm_error() -> (
    if(!global_c1 || !global_c2, return('r Сначала задай точки: /iceboom pos_a и /iceboom pos_b'));
    if(global_busy || global_armed, return('r Уже идёт отсчёт, взрыв или превью!'));
    if(_volume() > global_max_blocks,
        return('r Зона слишком большая: ' + _volume() + ' из ' + global_max_blocks)
    );
    null
);

_arm() -> (
    global_armed = true;
    global_busy = true;
    global_run += 1;

    c = _center();
    sound('block.beacon.activate', c, 2.0, 0.5, 'player');
    sound('entity.elder_guardian.curse', c, 1.0, 1.4, 'player');
    _all('r Зона заминирована! До начала взрывов: 1 минута 20 секунд.');

    _fuse(global_run, 0);
);

cmd_arm() -> (
    p = player();
    if(!p, return());
    error = _arm_error();
    if(error, print(p, format(error)); return());
    _arm();
);

// Мгновенное тестовое воспроизведение с автоматическим восстановлением блоков.
cmd_preview() -> (
    p = player();
    if(!p, return());
    error = _arm_error();
    if(error, print(p, format(error)); return());
    global_armed = true;
    global_busy = true;
    global_preview_active = true;
    global_preview_snapshot = [];
    _all('y Запущено превью на 5 минут. Для немедленного отката: /iceboom rollback');
    _all('w Не размещайте и не изменяйте блоки внутри зоны до завершения превью.');
    _explode(true);
);

_rollback_preview() -> (
    if(!global_preview_active, return(false));
    without_updates(
        for(global_preview_snapshot, set(_:0, _:1))
    );
    global_preview_snapshot = [];
    global_preview_active = false;
    global_busy = false;
    global_armed = false;
    _remove_debris();
    run('stopsound @a ambient compsystem:lore_bgm4');
    _all('g Превью завершено: блоки восстановлены.');
    true
);

cmd_rollback() -> (
    p = player();
    if(!p, return());
    if(!global_preview_active,
        print(p, format('r Сейчас нет активного превью для отката.'));
        return()
    );
    global_run += 1;
    _rollback_preview();
    print(p, format(_prefix(), 'g Мир восстановлен, оставшиеся волны отменены.'));
);

// ===== редстоун =====
cmd_trigger() -> (
    p = player();
    if(!p, return());
    b = query(p, 'trace', 6, 'blocks');
    if(!b, print(p, format('r Наведи прицел на блок (до 6 блоков)')); return());
    global_trigger = pos(b);
    global_trigger_dim = current_dimension();
    global_powered = power(global_trigger) > 0;
    print(p, format(_prefix(), 'w Детонатор: ', 'c ' + global_trigger));
    particle('dust{color:[1.0,0.2,0.2],scale:1.5}', global_trigger + [0.5, 0.5, 0.5], 40, 0.5, 0);
    sound('block.lever.click', global_trigger, 1.0, 0.6, 'player');
);

// срабатывает в момент, когда на детонатор подали сигнал
__on_tick() -> (
    if(!global_trigger, return());
    in_dimension(global_trigger_dim,
        powered = power(global_trigger) > 0;
        if(powered && !global_powered,
            error = _arm_error();
            if(error, _all(error), _arm())
        );
        global_powered = powered
    );
);

cmd_reset() -> (
    p = player();
    global_run += 1;
    if(global_preview_active, _rollback_preview());
    global_armed = false;
    global_busy = false;
    global_c1 = null;
    global_c2 = null;
    global_trigger = null;
    global_powered = false;
    _remove_debris();
    run('stopsound @a ambient compsystem:lore_bgm4');
    if(p, print(p, format(_prefix(), 'l Сброшено.')));
);

// ===== таймер =====
_fuse(id, t) -> (
    if(id != global_run || !global_armed, return());
    if(t >= global_fuse, _explode(false); return());

    c = _center();
    r = _radius();
    k = t / global_fuse;
    left = ceil((global_fuse - t) / 20);

    // Две холодные спирали постепенно ускоряются и сжимаются.
    h = _bounds():4 - _bounds():1 + 1;
    rr = r * (1.3 - 0.5 * k);
    for([0, 180],
        a = t * (10 + 20 * k) + _;
        y = _bounds():1 + (t % 20) / 20 * h;
        particle('soul_fire_flame', [c:0 + cos(a) * rr, y, c:2 + sin(a) * rr], 3, 0.05, 0);
        particle('end_rod', [c:0 + cos(a) * rr, y, c:2 + sin(a) * rr], 1, 0, 0)
    );
    particle('snowflake', c, floor(5 + 30 * k), r / 2, 0.05);

    // Новый сигнал compsystem:error; интервалы учащаются к концу отсчёта.
    step = if(k < 0.5, 80, k < 0.8, 40, k < 0.95, 20, 10);
    if(t % step == 0,
        run(str('playsound compsystem:error ambient @a %.2f %.2f %.2f 1 2', c:0, c:1, c:2));
        _outline(if(k < 0.5,
            'dust{color:[0.3,0.8,1.0],scale:1.2}',
            'dust{color:[1.0,0.2,0.2],scale:1.2}'))
    );

    // Только чат — титры и actionbar больше не используются.
    if(t > 0 && t % 400 == 0,
        _all('w До начала взрывов осталось: ' + left + ' сек.')
    );

    if(rand(1) < k * 0.35,
        sound('block.glass.break', c, 1.5, 0.5 + rand(1.2), 'player')
    );
    if(t == global_fuse - 30, sound('entity.warden.sonic_charge', c, 4.0, 1.0, 'player'));
    if(global_fuse - t <= 30,
        _sphere(c, (global_fuse - t) / 30 * (r + 4) + 0.3, 'dust{color:[0.6,0.9,1.0],scale:1.8}', 120)
    );

    schedule(2, '_fuse', id, t + 2);
);

// ===== взрыв =====
_block_nbt(b) -> (
    name = str(b);
    if(!(name ~ ':'), name = 'minecraft:' + name);
    props = join(',', map(pairs(block_state(b)), str('%s:"%s"', _:0, _:1)));
    str('{Name:"%s",Properties:{%s}}', name, props)
);

_remove_debris() -> for(entity_selector('@e[tag=icemine]'), modify(_, 'remove'));

_sphere(c, r, effect, points) -> (
    loop(points,
        y = 1 - 2 * (_ + 0.5) / points;
        w = sqrt(1 - y * y);
        a = _ * 137.5;
        particle(effect, [c:0 + cos(a) * w * r, c:1 + y * r, c:2 + sin(a) * w * r], 1, 0, 0)
    )
);

_shockwave(c, step) -> (
    r = 2 + step * 1.8;
    _sphere(c, r, 'snowflake', 140);
    _sphere(c, r * 0.8, 'dust{color:[0.7,0.9,1.0],scale:3.0}', 60);
    _ring(c, r * 1.3, c:1, 'end_rod', 50);
);

// ледяной столб в небо
_pillar(c, step) -> (
    y = c:1 + step * 2;
    particle('end_rod', [c:0, y, c:2], 25, 0.3, 0.08);
    particle('soul_fire_flame', [c:0, y, c:2], 20, 0.5, 0.05);
    _ring(c, 1.5, y, 'snowflake', 16);
);

// один "слой" разрушения: от центра к краям
_blast_wave(id, c, part, chance) -> (
    if(id != global_run, return());
    without_updates(
        for(part, set(_:1, 'air'))
    );
    for(part,
        pos = _:1;
        if(rand(1) < 0.06,
            particle('explosion', pos + [0.5, 0.5, 0.5], 1, 0, 0);
            particle('snowflake', pos + [0.5, 0.5, 0.5], 8, 0.5, 0.15)
        );
        if(rand(1) < chance,
            dx = pos:0 + 0.5 - c:0;
            dy = pos:1 + 0.5 - c:1;
            dz = pos:2 + 0.5 - c:2;
            len = max(0.5, sqrt(dx * dx + dy * dy + dz * dz));
            power = 0.5 + rand(0.9);
            vx = dx / len * power + rand(0.8) - 0.4;
            vy = dy / len * power * 0.5 + 0.3 + rand(0.8);
            vz = dz / len * power + rand(0.8) - 0.4;
            // часть осколков превращается в лёд
            mat = if(rand(1) < 0.3,
                '{Name:"minecraft:' + if(rand(1) < 0.5, 'packed_ice', 'blue_ice') + '"}',
                _:2);
            nbt = str('{BlockState:%s,Time:1,DropItem:0b,CancelDrop:%s,Tags:["icemine"],Motion:[%.3fd,%.3fd,%.3fd]}',
                mat, if(global_place_debris, '0b', '1b'), vx, vy, vz);
            spawn('falling_block', [pos:0 + 0.5, pos:1, pos:2 + 0.5], nbt)
        )
    );
    if(length(part),
        sound('entity.generic.explode', part:0:1, 2.0, 0.6 + rand(0.8), 'player')
    );
);

_ground(x, z, top, bottom) -> (
    loop(top - bottom + 1,
        y = top - _;
        if(!air([x, y, z]) && air([x, y + 1, z]), return(y))
    );
    null
);

// ледяной шип растёт по одному уровню
_spike(id, base, lean, height, level) -> (
    if(id != global_run || level >= height, return());
    x = floor(base:0 + lean:0 * level);
    y = base:1 + level;
    z = floor(base:2 + lean:1 * level);
    cells = [[x, y, z]];
    if(level < height / 3,
        cells += [x + 1, y, z]; cells += [x - 1, y, z];
        cells += [x, y, z + 1]; cells += [x, y, z - 1]
    );
    mat = if(level >= height - 2, 'ice', rand(1) < 0.5, 'blue_ice', 'packed_ice');
    without_updates(
        for(cells,
            if(air(_),
                if(global_preview_active, global_preview_snapshot += [[_, block(_)]]);
                set(_, mat)
            )
        )
    );
    particle('snowflake', [x + 0.5, y + 0.5, z + 0.5], 10, 0.4, 0.05);
    if(level % 2 == 0, sound('block.amethyst_block.place', [x, y, z], 2.0, 0.5 + level * 0.1, 'player'));
    schedule(2, '_spike', id, base, lean, height, level + 1);
);

_spikes(id, c, r, top, bottom) -> (
    if(id != global_run, return());
    loop(global_spikes,
        a = _ * 360 / global_spikes + rand(20);
        d = r * (0.5 + rand(0.8));
        x = floor(c:0 + cos(a) * d);
        z = floor(c:2 + sin(a) * d);
        g = _ground(x, z, top, bottom);
        if(g != null,
            tilt = 0.2 + rand(0.4);
            schedule(floor(rand(12)), '_spike', id, [x, g + 1, z], [cos(a) * tilt, sin(a) * tilt], 3 + floor(rand(5)), 0)
        )
    )
);

_explode(preview) -> (
    if(!global_armed, return());

    if(preview,
        global_preview_active = true;
        global_preview_snapshot = []
    );

    [x1, y1, z1, x2, y2, z2] = _bounds();
    c = _center();
    r = _radius();
    e_ = global_ragged;
    skip = ['air', 'cave_air', 'void_air', 'light', 'water', 'lava', 'moving_piston', 'fire', 'soul_fire', 'bedrock', 'barrier'];

    found = [];  // блоки для разрушения: [расстояние, позиция, nbt]
    frost = [];  // блоки, которые будут заморожены вокруг кратера
    volume(x1 - e_, y1 - min(1, e_), z1 - e_, x2 + e_, y2 + e_, z2 + e_,
        // Блок-сущности (сундуки, печи и т.п.) не трогаем.
        if((skip ~ str(_)) == null && block_data(_) == null,
            [x, y, z] = pos(_);
            out = max(0, x1 - x, x - x2, y - y2, z1 - z, z - z2);
            below = y < y1;
            if(!below && (out == 0 || rand(1) < 0.6 / out),
                (
                    found += [sqrt((x + 0.5 - c:0) * (x + 0.5 - c:0) + (y + 0.5 - c:1) * (y + 0.5 - c:1) + (z + 0.5 - c:2) * (z + 0.5 - c:2)) + rand(1.5), [x, y, z], _block_nbt(_)];
                    if(preview, global_preview_snapshot += [[[x, y, z], block(_)]] )
                ),
                solid(_) && rand(1) < 0.35,
                (
                    frost += [[x, y, z]];
                    if(preview, global_preview_snapshot += [[[x, y, z], block(_)]] )
                )
            )
        )
    );

    global_armed = false;
    global_run += 1;
    id = global_run;
    global_busy = true;

    // Разрушение и визуальные импульсы распределены равномерно на 5 минут.
    found = sort_key(found, _:0);
    total = length(found);
    size = max(1, ceil(total / global_blast_waves));
    chance = min(1, global_max_debris / max(1, total));
    loop(global_blast_waves,
        from = _ * size;
        if(from < total,
            schedule(_ * global_blast_interval, '_blast_wave', id, c, slice(found, from, min(total, from + size)), chance)
        );
        schedule(_ * global_blast_interval, '_blast_pulse', id, c, r, _)
    );

    // Заморозка тоже попадает в снимок превью.
    without_updates(
        for(frost, set(_, if(rand(1) < 0.7, 'packed_ice', 'blue_ice')))
    );

    if(global_spikes > 0, schedule(30, '_spikes', id, c, r + 1, y2, y1 - 6));

    // При превью сущности не получают отбрасывание и эффекты.
    if(global_knockback && !preview,
        reach = r + 6;
        for(entity_area('living', c, [reach, reach, reach]),
            epos = query(_, 'pos');
            dx = epos:0 - c:0;
            dz = epos:2 - c:2;
            len = max(0.5, sqrt(dx * dx + dz * dz));
            modify(_, 'motion', [dx / len * 1.4, 0.8, dz / len * 1.4]);
            modify(_, 'effect', 'slowness', 100, 2);
            modify(_, 'effect', 'darkness', 40, 0)
        )
    );

    // Большой стартовый импульс и фоновая композиция.
    particle('explosion_emitter', c, 6, r / 2, 0);
    particle('sonic_boom', c, 1, 0, 0);
    particle('snowflake', c, 1200, 1.0, 0.7);
    particle('end_rod', c, 400, 0.5, 0.8);
    run(str('playsound compsystem:lore_bgm4 ambient @a %.2f %.2f %.2f 1 1 1', c:0, c:1, c:2));
    sound('entity.generic.explode', c, 6.0, 0.5, 'player');
    sound('entity.lightning_bolt.thunder', c, 6.0, 0.6, 'player');
    sound('entity.warden.sonic_boom', c, 4.0, 0.5, 'player');
    sound('entity.ender_dragon.growl', c, 3.0, 0.6, 'player');

    loop(8, schedule(_ * 2, '_shockwave', c, _));
    loop(14, schedule(_, '_pillar', c, _));

    _all(if(preview, 'y Превью идёт 5 минут. Для немедленного отката: /iceboom rollback', 'w ВЗРЫВНАЯ ФАЗА НАЧАЛАСЬ. Продолжительность: 5 минут.'));
    _all('w Блоков в очереди на разрушение: ' + total);
    schedule(global_blast_duration, '_finish_blast', id, preview);
);

// Длительные визуальные импульсы между волнами разрушения.
_blast_pulse(id, c, r, step) -> (
    if(id != global_run || !global_busy, return());
    k = step / max(1, global_blast_waves - 1);
    reach = max(1, (r + 8) * k);
    y = c:1 + sin(step * 13) * (1.0 + k * 2.0);
    _ring(c, reach, y, 'end_rod', 48);
    _ring(c, reach * 0.72, y + 0.4, 'snowflake', 36);
    if(step % 2 == 0,
        particle('explosion', [c:0 + cos(step * 31) * reach, y, c:2 + sin(step * 31) * reach], 3, 0.8, 0.1)
    );
    if(step % 3 == 0,
        sound('entity.generic.explode', c, 2.5, 0.55 + rand(0.55), 'player');
        sound('block.amethyst_block.break', c, 2.0, 0.5 + rand(0.8), 'ambient')
    );
    if(step % 8 == 0,
        sound('entity.lightning_bolt.thunder', c, 3.0, 0.6 + rand(0.5), 'ambient');
        _sphere(c, 2 + k * (r + 10), 'dust{color:[0.55,0.85,1.0],scale:1.4}', 72)
    );
);

_finish_blast(id, preview) -> (
    if(id != global_run || !global_busy, return());
    _remove_debris();
    if(preview,
        _rollback_preview(),
        global_busy = false;
        global_preview_active = false;
        global_preview_snapshot = [];
        run('stopsound @a ambient compsystem:lore_bgm4');
        _all('g Взрывная фаза завершена.')
    )
);

__on_close() -> (
    if(global_preview_active, _rollback_preview());
    _remove_debris()
);
