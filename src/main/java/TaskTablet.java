import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The "tablet" shown at the end of the game (over the ending video, at 1:24).
 * One page per task that appeared in the game: its purpose, how to do it in real life, and whether Robi did it.
 * Drawn in the game's 960 x 540 view (EndingVideo scales it to the window).
 */
final class TaskTablet {
    private TaskTablet() { }

    // ------------------------------------------------------------------ what each task is for + how to do it for real
    /** name -> {purpose, how to complete (English), purpose, how to complete (Tagalog)} */
    static final Map<String, String[]> INFO = new LinkedHashMap<>();
    private static void info(String name, String purpose, String how, String purposeTl, String howTl) { INFO.put(name, new String[]{purpose, how, purposeTl, howTl}); }
    static {
        info("Bring outdoor items indoors",
                "Strong winds can turn chairs, plant pots and toys into flying objects that break windows and hurt people.",
                "Collect everything loose in the yard (chairs, pots, toys, buckets) and store it inside the house or garage before the wind gets strong.",
                "Kayang liparin ng malakas na hangin ang mga upuan, paso at laruan, at makabasag ng bintana o makasakit ng tao.",
                "Ipunin ang lahat ng nakakalat sa bakuran (upuan, paso, laruan, timba) at itago sa loob ng bahay o garahe bago lumakas ang hangin.");
        info("Patch ceiling damage",
                "A hole in the roof lets rain leak in, which ruins the ceiling, wiring and your things, and can make the ceiling fall.",
                "With an adult, cover the hole from outside with a board or tarp, nail it down and seal the edges with roof sealant. Put a bucket under any leak inside. Never climb the roof during the storm.",
                "Pinapapasok ng butas sa bubong ang ulan, na sumisira sa kisame, kuryente at mga gamit, at puwedeng magpabagsak ng kisame.",
                "Kasama ang isang nakatatanda, takpan ang butas mula sa labas ng tabla o trapal, ipako at selyuhan ang gilid. Lagyan ng timba ang tagas sa loob. Huwag umakyat sa bubong habang may bagyo.");
        info("Reinforce the doors",
                "Strong winds and flying debris can force doors open and let wind and water rush into the house.",
                "Close and lock all doors, add a bolt or a brace, cover glass panels with plywood, and put sandbags or a door stopper at the bottom.",
                "Kayang buksan ng malakas na hangin at lumilipad na kalat ang mga pinto at papasukin ang hangin at tubig.",
                "Isara at i-lock ang lahat ng pinto, lagyan ng trangka o pangharang, takpan ng plywood ang salamin, at lagyan ng sandbag ang ibaba.");
        info("Reinforce windows with plywood",
                "Flying debris can shatter glass. Broken windows let wind and rain in and the glass can cut people.",
                "Cut plywood a little bigger than the window (about 10 cm on each side) and nail or screw it over the frame from outside. Tape alone does NOT stop glass from breaking.",
                "Kayang basagin ng lumilipad na kalat ang salamin. Papasok ang hangin at ulan, at puwedeng makasugat ang bubog.",
                "Gupitin ang plywood nang medyo mas malaki sa bintana (mga 10 cm bawat gilid) at ipako sa frame mula sa labas. Hindi sapat ang tape para hindi mabasag ang salamin.");
        info("Clear gutters and drains",
                "Clogged gutters and drains overflow, so rainwater floods around and into the house.",
                "Wearing gloves, scoop leaves and trash out of the gutters and drains into a garbage bag, then pour water to check that it flows freely.",
                "Umaapaw ang baradong alulod at kanal, kaya bumabaha sa paligid at loob ng bahay.",
                "Gamit ang guwantes, kunin ang mga dahon at basura sa alulod at kanal at ilagay sa garbage bag, saka buhusan ng tubig para masigurong umaagos ito.");
        info("Turn on the radio for advisories",
                "Weather bulletins and local government warnings tell you the storm signal and when you have to evacuate.",
                "Use a battery-powered radio, tune in to a news station and listen to updates regularly. Keep spare batteries, and also follow official alerts on your phone.",
                "Sinasabi ng weather bulletin at ng lokal na pamahalaan ang signal ng bagyo at kung kailan dapat lumikas.",
                "Gumamit ng de-bateryang radyo, makinig sa news station at sa mga update. Maghanda ng ekstrang baterya at sundan din ang mga opisyal na alerto sa telepono.");
        info("Prepare survival kit (food, water, first aid)",
                "After a typhoon you might have no electricity, water or open stores for several days.",
                "Pack a waterproof bag with: drinking water, ready-to-eat food, a can opener, a first aid kit, a flashlight, spare batteries, medicines, copies of IDs, some cash and hygiene items. Pack enough for 3 days.",
                "Pagkatapos ng bagyo, puwedeng walang kuryente, tubig o bukas na tindahan nang ilang araw.",
                "Maglagay sa waterproof na bag ng: inuming tubig, pagkaing handa nang kainin, abrelata, first aid kit, flashlight, ekstrang baterya, gamot, kopya ng ID, pera at gamit panlinis ng katawan. Sapat para sa 3 araw.");
        info("Put survival kit near the exit",
                "In an emergency you must leave fast. There is no time to look for your bag.",
                "Keep the survival kit beside the main door, where every family member knows it is, without blocking the way out.",
                "Sa emergency, kailangang umalis agad. Wala nang oras para hanapin ang bag.",
                "Ilagay ang survival kit sa tabi ng pangunahing pinto, kung saan alam ng buong pamilya, nang hindi nakaharang sa daanan.");
        info("Store documents in waterproof container",
                "Birth certificates, IDs and land titles are very hard to replace if they get wet or lost.",
                "Put important papers in zip-lock bags inside a waterproof box. Keep it in a high place or in your survival kit, and take photos of them as a backup.",
                "Mahirap palitan ang birth certificate, ID at titulo ng lupa kapag nabasa o nawala.",
                "Ilagay ang mahahalagang papeles sa zip-lock bag sa loob ng waterproof na lalagyan. Itago sa mataas na lugar o sa survival kit, at kunan ng litrato bilang backup.");
        info("Seal clothes and blankets in plastic",
                "Dry clothes and blankets keep your family warm and healthy even if the house gets wet.",
                "Fold clothes and blankets into plastic bags or bins, seal them tightly and store them on a high shelf.",
                "Ang tuyong damit at kumot ang magpapainit at magpapanatiling malusog sa pamilya kahit mabasa ang bahay.",
                "Itupi ang mga damit at kumot sa plastic bag o lalagyan, isara nang mahigpit at ilagay sa mataas na istante.");
        info("Charge phones and power banks",
                "Phones are needed to call for help and to get alerts during a blackout.",
                "Fully charge all phones and power banks before the storm. Save battery by lowering the brightness and closing apps you don't need.",
                "Kailangan ang telepono para humingi ng tulong at makatanggap ng alerto kapag brownout.",
                "I-full charge ang lahat ng telepono at power bank bago ang bagyo. Tipirin ang baterya: ibaba ang liwanag ng screen at isara ang mga app na hindi kailangan.");
        info("Write emergency contacts on the notice board",
                "If phones die or get lost, everyone still knows who to call for help.",
                "Write the numbers of family members, the barangay, the nearest hospital, the fire station and 911 on paper. Post it where everyone can see it and put a copy in the survival kit.",
                "Kapag na-lowbat o nawala ang telepono, alam pa rin ng lahat kung sino ang tatawagan.",
                "Isulat sa papel ang numero ng pamilya, barangay, pinakamalapit na ospital, bumbero at 911. Idikit kung saan makikita ng lahat at maglagay ng kopya sa survival kit.");
        info("Restock the first aid kit",
                "Injuries are common during storms and cleanups, and hospitals may be hard to reach.",
                "Check the kit and replace used or expired items: bandages, gauze, antiseptic, alcohol, fever medicine and your family's own medicines.",
                "Karaniwan ang sugat tuwing bagyo at paglilinis pagkatapos, at puwedeng mahirap pumunta sa ospital.",
                "Tingnan ang kit at palitan ang nagamit o expired: bendahe, gasa, antiseptic, alcohol, gamot sa lagnat at mga maintenance na gamot ng pamilya.");
        info("Stock canned food and biscuits",
                "Stores may close, and you may not be able to cook without electricity or gas.",
                "Buy food that does not spoil and needs no cooking, like canned goods and biscuits, enough for at least 3 days. Don't forget a can opener.",
                "Puwedeng magsara ang mga tindahan at hindi makapagluto kapag walang kuryente o gas.",
                "Bumili ng pagkaing hindi agad nasisira at hindi na kailangang lutuin, tulad ng de-lata at biskwit, sapat para sa 3 araw. Huwag kalimutan ang abrelata.");
        info("Park the car in the garage",
                "Flying debris and falling trees can damage a car left outside, and floods can sweep it away.",
                "Park in a garage or on high ground, away from trees and electric posts. Fill up the gas tank before the storm.",
                "Masisira ng lumilipad na kalat at natutumbang puno ang sasakyang nasa labas, at puwede itong tangayin ng baha.",
                "Iparada sa garahe o sa mataas na lugar, malayo sa puno at poste ng kuryente. Magpakarga ng gasolina bago ang bagyo.");
        info("Fill water jugs with clean water",
                "The water supply can be cut off or become dirty for days after a typhoon.",
                "Wash the containers, fill them with clean drinking water and cover them tightly. Store about 4 liters per person for each day.",
                "Puwedeng mawalan o dumumi ang tubig nang ilang araw pagkatapos ng bagyo.",
                "Hugasan ang mga lalagyan, punuin ng malinis na inuming tubig at takpan nang mahigpit. Mag-imbak ng mga 4 na litro bawat tao kada araw.");
        info("Bring the dog inside",
                "Pets left outside can get hurt, lost or drown in a flood.",
                "Bring pets into a safe room with food, water and their bed. Prepare a leash or carrier in case you have to evacuate.",
                "Puwedeng masaktan, mawala o malunod sa baha ang alagang hayop na naiwan sa labas.",
                "Ipasok ang alaga sa ligtas na kuwarto na may pagkain, tubig at higaan. Maghanda ng tali o carrier kung sakaling lumikas.");
        info("Turn off the LPG tank valve",
                "A damaged hose can leak gas and cause a fire or an explosion.",
                "Turn the valve on the LPG tank clockwise until it is fully closed, and check that all stove knobs are off. Never use a lighter or match to check for leaks.",
                "Puwedeng tumagas ang gas mula sa sirang hose at magdulot ng sunog o pagsabog.",
                "Ipihit pakanan ang valve ng LPG hanggang tuluyang sarado, at siguraduhing patay ang lahat ng knob ng kalan. Huwag gumamit ng lighter o posporo para maghanap ng tagas.");
        info("Elevate the electric panel",
                "If floodwater reaches the electric panel, it can cause electrocution and fires.",
                "Have a licensed electrician move the panel and outlets above the flood level. If water is about to enter the house, switch off the main breaker with dry hands.",
                "Kapag inabot ng baha ang electric panel, puwedeng makuryente ang tao o magkasunog.",
                "Ipalipat sa lisensyadong electrician ang panel at saksakan nang mas mataas sa abot ng baha. Kung papasok na ang tubig, patayin ang main breaker gamit ang tuyong kamay.");
        info("Build a sandbag barrier",
                "Sandbags block or slow down floodwater before it gets into the house.",
                "Fill bags halfway with sand and fold the top. Lay them in rows like bricks, overlapping each other, in front of doors and low openings, and press each one down.",
                "Hinaharangan o pinababagal ng sandbag ang baha bago ito makapasok sa bahay.",
                "Punuin ng buhangin ang sako hanggang kalahati at itupi ang dulo. Isalansan na parang hollow block, magkakapatong, sa harap ng pinto at mababang bukana, at diinan bawat isa.");
        info("Install check valves on drains",
                "Floodwater can be pushed back up through floor drains and toilets into the house.",
                "Have a plumber install backflow (check) valves on the drain pipes. Until then, plug floor drains and put a sandbag in the toilet bowl during a flood.",
                "Puwedeng bumalik paakyat ang baha sa floor drain at inidoro papasok sa bahay.",
                "Magpakabit sa tubero ng check valve sa mga tubo ng drain. Habang wala pa, takpan ang floor drain at lagyan ng sandbag ang inidoro kapag may baha.");
        info("Move valuables and furniture upstairs",
                "Floodwater ruins appliances, furniture, photos and other things you care about.",
                "Move electronics, papers and important belongings to the upper floor or high shelves. Raise heavy furniture on blocks.",
                "Sinisira ng baha ang mga appliance, muwebles, litrato at iba pang mahahalagang gamit.",
                "Iakyat sa itaas na palapag o sa mataas na istante ang mga electronics, papeles at mahahalagang gamit. Ipatong sa hollow block ang mabibigat na muwebles.");
        info("Move hazardous materials higher",
                "Paint, pesticides, fuel and cleaning chemicals can spill into floodwater and poison people and animals.",
                "Close the containers tightly and store them on high shelves or upstairs, far away from food and water.",
                "Puwedeng tumagas sa baha ang pintura, pesticide, gasolina at kemikal at makalason ng tao at hayop.",
                "Isara nang mahigpit ang mga lalagyan at ilagay sa mataas na istante o sa itaas, malayo sa pagkain at tubig.");
        info("Disconnect electrical appliances",
                "Power surges and water can damage appliances and start fires.",
                "Unplug appliances like the TV, refrigerator and rice cooker before the flood. Never touch plugs or switches with wet hands or while standing in water.",
                "Puwedeng masira ang mga appliance at magsimula ang sunog dahil sa power surge at tubig.",
                "Hugutin sa saksakan ang TV, ref at rice cooker bago bumaha. Huwag hawakan ang saksakan o switch kapag basa ang kamay o nakatayo sa tubig.");
        info("Identify evacuation routes",
                "Knowing the safest way out saves time and lives when you have to evacuate.",
                "Find your barangay's evacuation center, plan two routes that avoid rivers and low areas, and agree on a family meeting place. Practice the route together.",
                "Nakakatipid ng oras at nakakaligtas ng buhay ang pag-alam sa pinakaligtas na daan palabas.",
                "Alamin ang evacuation center ng barangay, magplano ng dalawang daan na malayo sa ilog at mababang lugar, at magkasundo sa tagpuan ng pamilya. Sanayin ito nang magkakasama.");
        info("Dig a drainage ditch",
                "A ditch carries rainwater away so it doesn't pool against the walls of the house.",
                "With gloves and a shovel, dig a shallow channel that slopes from the yard to the street drain, and keep it clear of trash.",
                "Dinadala ng kanal palayo ang tubig-ulan para hindi ito maipon sa pader ng bahay.",
                "Gamit ang guwantes at pala, maghukay ng mababaw na kanal na pababa mula sa bakuran papunta sa kanal sa kalye, at panatilihin itong walang basura.");
        info("Prune tree branches",
                "Weak or overhanging branches can snap off and hit the roof, windows or power lines.",
                "Cut dead branches and branches that hang over the house using loppers. Leave branches near power lines to professionals.",
                "Puwedeng mabali ang mahihina o nakalaylay na sanga at tumama sa bubong, bintana o kawad ng kuryente.",
                "Putulin gamit ang loppers ang mga patay na sanga at mga sangang nakalaylay sa bahay. Ipaubaya sa eksperto ang mga sangang malapit sa kawad ng kuryente.");
        info("Remove large tree",
                "A big, weak or leaning tree near the house can fall on it during strong winds.",
                "Call a professional tree cutter or your barangay, and do it long before typhoon season. Never cut down a big tree by yourself.",
                "Ang malaki, mahina o nakatagilid na puno malapit sa bahay ay puwedeng bumagsak dito sa malakas na hangin.",
                "Tumawag ng propesyonal na tagaputol ng puno o sa barangay, at gawin ito bago pa ang tag-ulan. Huwag pumutol ng malaking puno nang mag-isa.");
        info("Weigh down the roof with old tires",
                "Strong winds can lift loose roof sheets and blow them away.",
                "Before the storm, an adult can put old tires or sandbags along the roof edges and fix loose sheets with roofing nails and straps. Never go up on the roof during the storm.",
                "Kayang iangat at liparin ng malakas na hangin ang maluwag na yero.",
                "Bago ang bagyo, puwedeng lagyan ng nakatatanda ng lumang gulong o sandbag ang gilid ng bubong at ipako nang maayos ang maluwag na yero. Huwag umakyat sa bubong habang may bagyo.");
        info("Secure outdoor items with rope",
                "Heavy things that can't be brought inside can still be pushed or lifted by the wind.",
                "Tie them to a sturdy post, tree or fence with strong rope and tight knots.",
                "Kahit mabibigat na gamit na hindi maipasok ay puwedeng itulak o iangat ng hangin.",
                "Itali ang mga ito sa matibay na poste, puno o bakod gamit ang matibay na lubid at mahigpit na buhol.");
        info("Tie down trash bin lids",
                "Flying lids and scattered trash can hurt people and block the drains.",
                "Tie the lid shut with rope or a strap and move the bins to a sheltered spot.",
                "Puwedeng makasakit ang lumilipad na takip at kumalat ang basura at bumara sa kanal.",
                "Itali ang takip gamit ang lubid o strap at ilipat ang basurahan sa lugar na nasisilungan.");
        info("Pick up neighborhood debris",
                "Loose junk on the street becomes dangerous flying debris and clogs the drains.",
                "Wear gloves, collect the junk into garbage bags and throw it away properly. Help your neighbors do the same.",
                "Nagiging mapanganib na lumilipad na kalat ang mga basura sa kalye at bumabara sa kanal.",
                "Magsuot ng guwantes, ipunin ang kalat sa garbage bag at itapon nang maayos. Tulungan din ang mga kapitbahay.");
        info("Take down the laundry",
                "Clothes on the line get soaked or blown away, and the line can whip around in the wind.",
                "Bring the clothes inside, take down the clothespins and remove or tie down the clothesline.",
                "Mababasa o liliparin ang sampay, at puwedeng humampas ang sampayan sa hangin.",
                "Ipasok ang mga damit, alisin ang mga sipit, at tanggalin o itali ang sampayan.");
        info("Repair the loose fence",
                "Loose fence boards can be torn off and fly into windows or people.",
                "Hammer loose boards back with nails, replace broken ones and tie down any parts that still move.",
                "Puwedeng matanggal ang maluwag na tabla ng bakod at tumama sa bintana o tao.",
                "Ipako muli ang maluluwag na tabla, palitan ang mga sira at itali ang mga bahaging gumagalaw pa.");
        info("Find a flashlight",
                "During a blackout a flashlight is much safer than candles, which can start fires.",
                "Keep a working flashlight with fresh batteries in a place everyone knows, and test it before the storm.",
                "Kapag brownout, mas ligtas ang flashlight kaysa kandila na puwedeng magdulot ng sunog.",
                "Maglagay ng gumaganang flashlight na may bagong baterya sa lugar na alam ng lahat, at subukan ito bago ang bagyo.");
        info("Find the batteries",
                "Flashlights and radios are useless without working batteries.",
                "Store spare batteries in a dry place everyone knows, and check that they go in the right way (+ and -).",
                "Walang silbi ang flashlight at radyo kapag walang gumaganang baterya.",
                "Itago ang ekstrang baterya sa tuyong lugar na alam ng lahat, at siguraduhing tama ang pagkakalagay (+ at -).");
        info("Fix the circuit breaker",
                "A tripped breaker cuts the power. Turning it back on safely brings back the lights.",
                "With dry hands and feet, open the panel and push the tripped switch fully OFF, then ON. If it keeps tripping or there is water nearby, call an electrician.",
                "Napuputol ang kuryente kapag nag-trip ang breaker. Kapag ligtas itong naibalik, babalik ang ilaw.",
                "Gamit ang tuyong kamay at paa, buksan ang panel at itulak ang nag-trip na switch sa OFF, saka ON. Kung paulit-ulit itong nagti-trip o may tubig sa paligid, tumawag ng electrician.");
    }

    /** Called from GameText.load(): the Tagalog for the tablet. */
    static void loadTranslations() {
        for (String[] v : INFO.values()) { Lang.add(v[0], v[0], v[2]); Lang.add(v[1], v[1], v[3]); }
        Lang.add("Purpose of task:", "Purpose of task:", "Layunin ng gawain:");
        Lang.add("How to complete task:", "How to complete task:", "Paano gawin ito:");
        Lang.add("Task Status: Complete", "Task Status: Complete", "Katayuan: Tapos");
        Lang.add("Task Status: Incomplete", "Task Status: Incomplete", "Katayuan: Hindi tapos");
        Lang.add("FINISH", "FINISH", "TAPOS");
    }

    // ------------------------------------------------------------------ drawing (960 x 540)
    static final double TX = 170, TY = 18, TW = 620, TH = 440;                 // the tablet
    /** {x, y, w, h} */
    static final double[] LEFT = {TX + 18, TY + TH / 2 - 34, 46, 68}, RIGHT = {TX + TW - 64, TY + TH / 2 - 34, 46, 68}, FINISH = {480 - 90, 474, 180, 48};
    private static boolean in(double[] r, double x, double y) { return x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]; }
    /** @return 1 = left arrow, 2 = right arrow, 3 = finish, 0 = nothing (x, y in the 960 x 540 view) */
    static int hit(double x, double y) {
        if (in(LEFT, x, y)) return 1;
        if (in(RIGHT, x, y)) return 2;
        if (in(FINISH, x, y)) return 3;
        return 0;
    }

    private static Color c(int rgb) { return new Color(rgb); }

    /** One page: task name, purpose, how to do it, status. page / pages are 0-based / count. hover = hit() value under the mouse. */
    static void paint(Graphics2D g, String task, boolean done, int page, int pages, int hover) {
        String[] v = INFO.getOrDefault(task, new String[]{"", "", "", ""});
        double x = TX, y = TY, w = TW, h = TH;
        // body
        g.setColor(new Color(0, 0, 0, 90)); g.fill(new RoundRectangle2D.Double(x + 4, y + 8, w, h, 60, 60));
        g.setPaint(new GradientPaint(0, (float) y, c(0xD6DEE6), 0, (float) (y + h), c(0xAEB9C5))); g.fill(new RoundRectangle2D.Double(x, y, w, h, 60, 60));
        g.setColor(c(0x6E7884)); g.setStroke(new BasicStroke(3f)); g.draw(new RoundRectangle2D.Double(x, y, w, h, 60, 60));
        g.setColor(new Color(255, 255, 255, 120)); g.setStroke(new BasicStroke(2f)); g.draw(new RoundRectangle2D.Double(x + 5, y + 5, w - 10, h - 10, 54, 54)); g.setStroke(new BasicStroke(1f));
        g.setColor(c(0xE6ECF2)); g.fill(new RoundRectangle2D.Double(x + w / 2 - 70, y + 9, 140, 7, 7, 7));               // speaker
        g.setColor(c(0xE6ECF2)); g.fill(new Ellipse2D.Double(x + w - 70, y + 10, 6, 6));                                     // camera
        g.setColor(c(0x98A4B0)); g.fill(new RoundRectangle2D.Double(x - 3, y + h * 0.32, 5, 40, 3, 3)); g.fill(new RoundRectangle2D.Double(x - 3, y + h * 0.48, 5, 60, 3, 3));   // side buttons
        // screen
        double sx = x + 26, sy = y + 26, sw = w - 52, sh = h - 62;
        g.setColor(c(0x6E7884)); g.fill(new RoundRectangle2D.Double(sx - 4, sy - 4, sw + 8, sh + 8, 30, 30));
        g.setColor(c(0xE8EFF4)); g.fill(new RoundRectangle2D.Double(sx, sy, sw, sh, 26, 26));
        Shape clip = g.getClip(); g.clip(new RoundRectangle2D.Double(sx, sy, sw, sh, 26, 26));
        for (int i = 0; i < 2; i++) {                                                                                       // glare stripes
            double gx = sx + 40 + i * 120;
            Path2D band = new Path2D.Double(); band.moveTo(gx + 200, sy); band.lineTo(gx + 200 + (i == 0 ? 90 : 40), sy); band.lineTo(gx - 60 + (i == 0 ? 90 : 40), sy + sh); band.lineTo(gx - 60, sy + sh); band.closePath();
            g.setColor(new Color(255, 255, 255, i == 0 ? 120 : 80)); g.fill(band);
        }
        g.setClip(clip);
        g.setColor(c(0xD4DEE6)); g.fill(new RoundRectangle2D.Double(sx + 30, sy + 10, sw - 60, 6, 6, 6));                  // little bars
        g.fill(new RoundRectangle2D.Double(sx + 16, sy + sh - 16, 190, 5, 5, 5));
        g.setColor(c(0xFFFFFF)); g.fill(new RoundRectangle2D.Double(sx + sw - 82, sy + sh - 58, 5, 9, 4, 4)); g.fill(new RoundRectangle2D.Double(sx + sw - 74, sy + sh - 60, 5, 9, 4, 4));
        // home bar + 4 dots on the bezel
        g.setColor(c(0x98A4B0)); g.fill(new RoundRectangle2D.Double(x + w / 2 - 14, y + h - 24, 28, 6, 6, 6));
        for (int i = 0; i < 4; i++) { g.setColor(c(0x5A646E)); g.fill(new Ellipse2D.Double(x + w - 104 + i * 18, y + h - 27, 12, 12)); g.setColor(c(0x8A949E)); g.fill(new Ellipse2D.Double(x + w - 102 + i * 18, y + h - 25, 7, 7)); }

        // ---- the page ----
        double left = sx + 64, textW = sw - 136;
        String title = Lang.tr(task).toUpperCase();
        int ts = 40; Font tf = new Font("SansSerif", Font.BOLD, ts);
        g.setFont(tf);
        while (ts > 20 && g.getFontMetrics().stringWidth(title) * 1.08 > sw - 70) { ts--; tf = new Font("SansSerif", Font.BOLD, ts); g.setFont(tf); }
        List<String> tl = new ArrayList<>();
        if (g.getFontMetrics().stringWidth(title) * 1.08 > sw - 70) tl = wrap(g, title, (sw - 70) / 1.08); else tl.add(title);
        double ty = sy + 30 + ts;
        for (String l : tl) {                                                                                               // big heavy navy title
            double lw = g.getFontMetrics().stringWidth(l) * 1.08, lx = sx + (sw - lw) / 2;
            AffineTransform o = g.getTransform(); g.translate(lx, ty); g.scale(1.08, 1);
            g.setColor(c(0x183558));
            for (double d = -0.9; d <= 0.9; d += 0.9) { g.drawString(l, (float) d, 0f); g.drawString(l, 0f, (float) d); }
            g.setTransform(o);
            ty += ts + 2;
        }
        ty += 8;
        g.setFont(new Font("SansSerif", Font.BOLD, 21)); g.setColor(c(0x101010));
        g.drawString(Lang.tr("Purpose of task:"), (float) left, (float) ty); ty += 25;
        g.setFont(new Font("SansSerif", Font.PLAIN, 16)); g.setColor(c(0x26303C));
        for (String l : wrap(g, Lang.tr(v[0]), textW)) { g.drawString(l, (float) left, (float) ty); ty += 21; }
        ty += 12;
        g.setFont(new Font("SansSerif", Font.BOLD, 21)); g.setColor(c(0x101010));
        g.drawString(Lang.tr("How to complete task:"), (float) left, (float) ty); ty += 25;
        g.setFont(new Font("SansSerif", Font.PLAIN, 16)); g.setColor(c(0x26303C));
        for (String l : wrap(g, Lang.tr(v[1]), textW)) { if (ty > sy + sh - 34) break; g.drawString(l, (float) left, (float) ty); ty += 21; }
        // status (bottom right) + page number (bottom left)
        String st = Lang.tr(done ? "Task Status: Complete" : "Task Status: Incomplete");
        g.setFont(new Font("SansSerif", Font.BOLD, 15)); g.setColor(c(0x101010));
        g.drawString(st, (float) (sx + sw - 22 - g.getFontMetrics().stringWidth(st)), (float) (sy + sh - 14));
        g.setFont(new Font("SansSerif", Font.BOLD, 12)); g.setColor(c(0x7A8694));
        g.drawString((page + 1) + " / " + pages, (float) (sx + 18), (float) (sy + sh - 24));
        // orange arrows
        if (page > 0) arrow(g, LEFT, true, hover == 1);
        if (page < pages - 1) arrow(g, RIGHT, false, hover == 2);
        // FINISH button under the tablet
        double[] f = FINISH; boolean hv = hover == 3;
        g.setColor(new Color(0, 0, 0, 70)); g.fill(new RoundRectangle2D.Double(f[0] + 1, f[1] + 4, f[2], f[3], 22, 22));
        g.setPaint(new GradientPaint(0, (float) f[1], c(hv ? 0x3A64F0 : 0x1E4CE4), 0, (float) (f[1] + f[3]), c(hv ? 0xA6BAF4 : 0x8EA6F0)));
        g.fill(new RoundRectangle2D.Double(f[0], f[1], f[2], f[3], 22, 22));
        g.setColor(c(0x1A2A5A)); g.setStroke(new BasicStroke(1.4f)); g.draw(new RoundRectangle2D.Double(f[0], f[1], f[2], f[3], 22, 22)); g.setStroke(new BasicStroke(1f));
        String fs = Lang.tr("FINISH"); g.setFont(new Font("SansSerif", Font.BOLD, 19)); g.setColor(Color.WHITE);
        g.drawString(fs, (float) (f[0] + f[2] / 2 - g.getFontMetrics().stringWidth(fs) / 2.0), (float) (f[1] + 31));
    }

    private static void arrow(Graphics2D g, double[] r, boolean left, boolean hover) {
        double cx = r[0] + r[2] / 2, cy = r[1] + r[3] / 2, s = hover ? 1.12 : 1;
        Path2D p = new Path2D.Double();
        if (left) { p.moveTo(cx + 11 * s, cy - 26 * s); p.lineTo(cx - 13 * s, cy); p.lineTo(cx + 11 * s, cy + 26 * s); }
        else { p.moveTo(cx - 11 * s, cy - 26 * s); p.lineTo(cx + 13 * s, cy); p.lineTo(cx - 11 * s, cy + 26 * s); }
        p.closePath();
        g.setColor(c(hover ? 0xFFB030 : 0xF8A01C));
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(p); g.fill(p); g.setStroke(new BasicStroke(1f));
    }

    private static List<String> wrap(Graphics2D g, String text, double maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String t = line.length() == 0 ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(t) > maxW && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(t);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
}