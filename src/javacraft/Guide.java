package javacraft;
import static org.lwjgl.glfw.GLFW.*;

final class Guide {
    private int page;
    int pageIndex() { return page; }
    private static final String[] TITLES={"Управление","Первый день","Что ещё можно делать","Чат и команды"};
    private static final int[] ICONS={Block.GRASS,Block.CRAFTING_TABLE,Item.COMPASS,Item.BOOK};
    void open(Game game){page=0; game.screen=UI.SCR_GUIDE;}
    private void next(Game game){
        if(page==TITLES.length-1)game.screen=UI.SCR_TITLE;
        else page++;
    }
    void key(Game game,int code){
        if(code==GLFW_KEY_ESCAPE) game.screen=UI.SCR_TITLE;
        else if(code==GLFW_KEY_LEFT)page=Math.max(0,page-1);
        else if(code==GLFW_KEY_RIGHT||code==GLFW_KEY_ENTER)next(game);
    }
    private static String key(int k){return Settings.keyName(k);}
    private String[][] rows(){
        return switch(page){
            case 0 -> new String[][]{
                {key(Settings.keyForward)+" "+key(Settings.keyLeft)+" "+key(Settings.keyBack)+" "+key(Settings.keyRight),"Идти вперёд, влево, назад и вправо"},
                {key(Settings.keyJump),"Прыгнуть или всплыть"},
                {key(Settings.keySprint)+" / "+key(Settings.keySneak),"Бежать / красться у края блока"},
                {"ЛКМ","Удерживай, чтобы разбить блок. Кликни, чтобы ударить."},
                {"ПКМ","Поставить блок, открыть сундук или съесть еду"},
                {key(Settings.keyInventory)+" / "+key(Settings.keyDrop),"Открыть инвентарь / выбросить предмет"}};
            case 1 -> new String[][]{
                {"1. Дерево","Сруби несколько брёвен и подбери их."},
                {"2. Доски","Нажми "+key(Settings.keyInventory)+" и положи бревно в сетку крафта."},
                {"3. Верстак","Заполни досками все четыре клетки."},
                {"4. Кирка","На верстаке положи три доски в ряд сверху и две палки по центру под ними."},
                {"5. Укрытие","До ночи построй дом и освети его факелами."},
                {"6. Еда","Если проголодался, возьми еду и удерживай ПКМ."}};
            case 2 -> new String[][]{
                {"Выживание","Добывай руду, делай броню и исследуй пещеры."},
                {"Творчество","Открой каталог блоков клавишей "+key(Settings.keyInventory)+". Дважды нажми "+key(Settings.keyJump)+", чтобы взлететь."},
                {"Путешествия","Ищи деревни и храмы, строй порталы."},
                {"Механизмы","Соедини рычаг и лампу красной пылью."},
                {"С друзьями","Открой мир для сети через меню паузы. Другу нужен тот же выпуск игры."},
                {key(Settings.keyPerspective)+" / "+key(Settings.keyScreenshot),"Сменить вид камеры / сделать снимок"}};
            default -> new String[][]{
                {key(Settings.keyChat)+"   и   "+key(Settings.keyCommand),"Чат и ввод команд. Нажми Enter для отправки."},
                {"/help","Список команд. Tab дополняет ввод."},
                {"/coords","Узнать свои координаты"},
                {"/seed","Показать сид мира"},
                {"/time set day","Сделать день"},
                {"/gamemode creative","Включить творчество. Для выживания введи /gamemode survival."}};
        };
    }
    void draw(Game game,boolean click){
        UI u=game.ui;
        float w=Math.min(368,u.gw-16),h=Math.min(222,u.gh-8),x=(u.gw-w)/2,y=(u.gh-h)/2;
        u.rect(0,0,u.gw,u.gh,0x99080E19);
        u.rect(x,y,w,h,0xF015202E);
        u.rect(x,y,w*(page+1)/TITLES.length,2,0xFF63E7C3);
        u.drawItem(new Item.Stack(ICONS[page],1),x+10,y+9,17);
        Font.draw(TITLES[page],x+34,y+13,1.15f,0xFFFFFFFF,true);
        Font.draw((page+1)+" / "+TITLES.length,x+w-40,y+14,1,0xFF84EAD2,true);
        float left=page==3?107:Math.min(96,w*0.29f),step=(h-78)/6;
        int i=0;
        for(String[] r:rows()){
            float top=y+32+step*i++;
            u.rect(x+6,top,w-12,step-1,0x552F4257);
            float scale=Math.min(1f,(left-10)/Math.max(1,Font.width(r[0],1)));
            Font.draw(r[0],x+11,top+step/2-4,scale,0xFF87F3D0,true);
            float avail=w-left-22;
            String a=r[1],b="";
            if(Font.width(a,1)>avail){
                int split=a.lastIndexOf(' ');
                while(split>0&&Font.width(a.substring(0,split),1)>avail)split=a.lastIndexOf(' ',split-1);
                if(split>0){b=a.substring(split+1);a=a.substring(0,split);}
            }
            float size=Math.min(1f,avail/Math.max(1,Math.max(Font.width(a,1),Font.width(b,1))));
            float yy=top+step/2-(b.isEmpty()?4:9);
            Font.draw(a,x+left+10,yy,size,0xFFF6F8FF,true);
            if(!b.isEmpty())Font.draw(b,x+left+10,yy+10,size,0xFFF6F8FF,true);
        }
        String tip=page==3?"Для двух последних команд нужны читы.":"Листай стрелками. Esc возвращает в меню.";
        Font.drawCentered(tip,u.gw/2,y+h-40,1,0xFFFFDC91,true);
        float bw=(w-24)/3,by=y+h-26;
        if(u.mcButton("В меню",x+8,by,bw,19,click))game.screen=UI.SCR_TITLE;
        if(u.mcButton("Назад",x+12+bw,by,bw,19,click,page>0))page--;
        if(u.mcButton(page==3?"Готово":"Далее",x+16+2*bw,by,bw,19,click))next(game);
    }
}