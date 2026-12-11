__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true
};

global_pad_cooldown = {};

__on_player_uses_item(p, it, h) -> (
    if(!it || !it:2, return());
    cd = it:2:'components':'minecraft:custom_data';
    if(!cd || cd:'alien_pad' != 1, return());
    
    p_name = p~'name';
    t = tick_time();
    
    if(has(global_pad_cooldown, p_name) && t < global_pad_cooldown:p_name,
        display_title(p, 'actionbar', format('#FF5555 СИСТЕМА ЗАБЛОКИРОВАНА'), 0, 30, 5);
        return('cancel')
    );
    global_pad_cooldown:p_name = t + 120; // Кулдаун 6 секунд
    
    sound('block.respawn_anchor.deplete', pos(p), 1.0, 0.5, 'player');
    sound('block.note_block.bit', pos(p), 1.0, 0.5, 'player');
    
    print(p, format('#AA00AA [СИСТЕМА] ', '#AAAAAA Доступ к поврежденному сектору памяти...'));
    print(p, format('#555555 > ', '#AA00AA ' + 'ℸ ̣ ⍑ ᒷ  ℸ ̣ ᔑ ∷ ⊣ ᒷ ℸ ̣  ╎ ᓭ  ⍊ ᒷ ∷ ||  ⊣ 𝙹 𝙹 ↸  ᔑ ℸ ̣  ⍑ ╎ ↸ ╎ リ ⊣ ,  ʖ ⚍ ℸ ̣ ...'));
    
    particle('sculk_soul', pos(p), 10, 0.5, 1.0, 0.5, 0.05);
    modify(p, 'effect', 'nausea', 80, 0, false, false);
    
    // Часть 1 (через 2 секунды)
    schedule(40, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.note_block.bit', pos(p), 1.0, 0.7, 'player');
            print(p, format('#555555 > ', '#AA00AA ' + 'ᓭ ⍑ ᒷ  ∴ 𝙹 リ ’ ℸ ̣  ⊣ ᒷ ℸ ̣  ᔑ ∴ ᔑ ||  ∴ ╎ ℸ ̣ ⍑  ╎ ℸ ̣ .  𝙹 ⚍ ∷  ʖ 𝙹 ↸ ╎ ᒷ ᓭ  ᔑ ∷ ᒷ  ⎓ ᔑ ∷  ℸ ̣ 𝙹 𝙹 ...'));
            particle('sculk_charge_pop', pos(p), 5, 0.5, 0.5, 0.5, 0);
        ))
    ));
    
    // Часть 2 (через 4 секунды)
    schedule(80, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.note_block.bit', pos(p), 1.0, 0.9, 'player');
            print(p, format('#555555 > ', '#AA00AA ' + '╎ ꖎ ꖎ - ᓭ ⚍ ╎ ℸ ̣ ᒷ ↸  ⎓ 𝙹 ∷  ℸ ̣ ⍑ ᒷ  ᒷ リ ⍊ ╎ ∷ 𝙹 リ ᒲ ᒷ リ ℸ ̣  𝙹 リ  ℸ ̣ ⍑ ╎ ᓭ  ╎ ᓭ ꖎ ᔑ リ ↸ ...'));
        ))
    ));

    // Часть 3 (через 6 секунд)
    schedule(120, _(outer(p)) -> (
        if(p && !p~'removed', (
            sound('block.amethyst_block.resonate', pos(p), 1.0, 0.5, 'player');
            print(p, format('#555555 > ', '#AA00AA ' + '⚍ リ ꖎ ╎ ꖎ ᒷ  ⍑ ᒷ ∷ ᓭ .  ╎ ⎓  ∴ ᒷ  ↸ 𝙹 リ ’ ℸ ̣  ᒲ ᔑ リ ᔑ ⊣ ᒷ  ℸ ̣ 𝙹 ...'));
            print(p, format('#555555 > ', '#AA00AA ' + 'ᓵ ᔑ ℸ ̣ ᓵ ⍑  ⍑ ᒷ ∷  ∴ ╎ ℸ ̣ ⍑ ╎ リ  ᔑ リ  ⍑ 𝙹 ⚍ ∷  ᔑ リ ↸  ᔑ  ⍑ ᔑ ꖎ ⎓ ...'));
            print(p, format('#AA00AA [СИСТЕМА] ', '#FF5555 ОШИБКА. СВЯЗЬ ПРЕРВАНА.'));
            particle('sculk_soul', pos(p), 20, 0.5, 0.5, 0.5, 0.1);
        ))
    ));
    
    return('cancel')
);
