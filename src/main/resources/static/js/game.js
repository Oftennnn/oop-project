    // =====================================================================
    // หน้าเว็บทำหน้าที่ "แสดงผล + ส่งคำขอ" เท่านั้น
    // กติกา เงิน เทิร์น พื้นที่ spawn และผลแพ้ชนะ ตัดสินที่ Server (GameState)
    // ทุกครั้งที่ Server ส่งสถานะใหม่มา หน้าเว็บจะวาดใหม่จากสถานะนั้น
    // =====================================================================

    // ค่ากติกาทั้งหมดมาจาก Server (/api/config ← ไฟล์ config.txt) ห้าม hard-code ที่หน้าเว็บ
    let gameConfig = null;
    const configReady = fetch('/api/config')
        .then(r => r.json())
        .then(cfg => { gameConfig = cfg; })
        .catch(err => console.error("โหลด config จาก Server ไม่ได้", err));

    // จำห้องที่อยู่ไว้ในแท็บนี้ (sessionStorage) เพื่อให้รีเฟรชแล้วกลับเข้าห้องเดิมได้
    const SESSION_KEY = 'kombatSession';
    const STRATEGIES_KEY = 'kombatStrategies';

    let selectedGameMode = '';   // 'pvp' (duel) | 'pve' (solitaire) | 'eve' (auto)
    const MODE_TO_SERVER = { pvp: 'duel', pve: 'solitaire', eve: 'auto' };

    let stompClient = null;
    let currentRoomId = null;
    let myPlayerNumber = 0;      // 1 หรือ 2 (0 = ดูอย่างเดียว เช่น Bot vs Bot)

    let state = null;            // สถานะล่าสุดจาก Server
    let kinds = [];              // ชนิดมินเนี่ยนที่ตกลงกันแล้ว [{name, defense, strategy}]
    let proposedKinds = null;    // duel: ชนิดที่ P1 เสนอ (ให้ P2 ดูและยืนยัน)
    let setupStage = 'edit';     // 'edit' | 'sent' | 'waiting' | 'review'

    let selectedHex = null;
    let buyMode = false;
    let createPending = false;   // กำลังสร้างห้อง (รอ ROOM_CREATED / ROOM_TAKEN)
    let joinPending = false;     // กำลังขอเข้าห้อง (รอ START_SETUP / INVALID_CODE / ROOM_FULL)

    // โค้ดกลยุทธ์พื้นฐาน
    const defaultStrategy =
        `# ค้นหาศัตรูที่ใกล้ที่สุด
target = opponent
if (target) then {
    # หากพบศัตรู ให้ตรวจสอบงบประมาณก่อนดำเนินการ (ป้องกัน No-op)
    if (Budget - 25) then {
        # แยกค่าระยะทาง (dist) และทิศทาง (dir)
        dist = target / 10
        dir = target % 10
        if (dist - 1) then {
            # กรณีที่ 1: ศัตรูอยู่ไกล (ระยะ > 1) ให้เดินเข้าหาตามทิศทางที่พบ
            if (dir - 5) then move upleft else
            if (dir - 4) then move downleft else
            if (dir - 3) then move down else
            if (dir - 2) then move downright else
            if (dir - 1) then move upright else
            move up
        } else {
            # กรณีที่ 2: ศัตรูอยู่ประชิด (ระยะ = 1) ให้ยิงทันที
            if (dir - 5) then shoot upleft 20 else
            if (dir - 4) then shoot downleft 20 else
            if (dir - 3) then shoot down 20 else
            if (dir - 2) then shoot downright 20 else
            if (dir - 1) then shoot upright 20 else
            shoot up 20
        }
    } else done
} else {
    # หากไม่พบศัตรู ให้เดินเข้ากลางกระดาน แล้วเดินสุ่มเพื่อลาดตระเวนหา
    # (ถ้าเดินขึ้นอย่างเดียว มินเนี่ยนของ Player 1 ที่อยู่ขอบบนจะติดอยู่กับที่)
    if (Budget - 1) then {
        if (row - 5) then move up
        else if (4 - row) then move down
        else {
            d = random % 6
            if (d - 4) then move upleft else
            if (d - 3) then move downleft else
            if (d - 2) then move down else
            if (d - 1) then move downright else
            if (d) then move upright else
            move up
        }
    } else done
}
    `;

    // กลยุทธ์ของแต่ละชนิด (index 1..5) เริ่มต้นเป็น defaultStrategy
    let minionStrategies = {
        1: defaultStrategy,
        2: defaultStrategy,
        3: defaultStrategy,
        4: defaultStrategy,
        5: defaultStrategy
    };

    const archetypes = [
        // defense factor เป็นจำนวนเต็ม (สเปคไม่ได้กำหนดว่าเป็นทศนิยม)
        { icon: "🐘", name: "ธีรเดช", def: "3", color: "#989898", desc: "Elephant" },
        { icon: "🦈", name: "คฑาวุธ", def: "2", color: "#3b82f6", desc: "Shark" },
        { icon: "🦅", name: "ทศพล", def: "1", color: "#9e4e14", desc: "Eagle" },
        { icon: "🐆", name: "วัชราภรณ์", def: "1", color: "#f59e0b", desc: "Leopard" },
        { icon: "🐉", name: "กมลเนตร", def: "2", color: "#64c808", desc: "Dragon" }
    ];

    // กลยุทธ์ที่อัปโหลดไว้ในแท็บนี้ (กันหายตอนรีเฟรชระหว่าง setup)
    try {
        const saved = JSON.parse(sessionStorage.getItem(STRATEGIES_KEY) || '{}');
        Object.keys(saved).forEach(i => { if (typeof saved[i] === 'string') minionStrategies[i] = saved[i]; });
    } catch (e) { /* ข้อมูลเสีย ใช้ค่าเริ่มต้น */ }

    function setStrategy(index, text) {
        minionStrategies[index] = text;
        sessionStorage.setItem(STRATEGIES_KEY, JSON.stringify(minionStrategies));
    }

    window.onload = () => {
        if (!restoreSession() && document.getElementById("setupScreen").classList.contains("active")) {
            renderMinionForms();
        }
    };

    // ===================== จำห้อง / กลับเข้าห้องหลังรีเฟรช =====================

    function saveSession() {
        if (!currentRoomId) return;
        sessionStorage.setItem(SESSION_KEY, JSON.stringify({
            roomId: currentRoomId, player: myPlayerNumber, mode: selectedGameMode
        }));
    }

    // ออกจากห้อง (กด Back / Main Menu / เข้าห้องไม่สำเร็จ)
    function leaveRoom() {
        if (roomSubscription) {
            roomSubscription.unsubscribe();
            roomSubscription = null;
        }
        currentRoomId = null;
        myPlayerNumber = 0;
        state = null;
        proposedKinds = null;
        joinPending = false;
        createPending = false;
        sessionStorage.removeItem(SESSION_KEY);
    }

    function backToMainMenu() {
        leaveRoom();
        location.reload();
    }

    // ปุ่ม Exit ระหว่างเล่น: ถามก่อน แล้วกลับหน้าเมนูหลัก
    function exitGame() {
        if (confirm("Are you sure you want to exit to the main menu?\nYou will leave this game.")) {
            backToMainMenu();
        }
    }

    /** ถ้าแท็บนี้เคยอยู่ในห้อง ให้กลับเข้าไปที่หน้าจอเดิม @return true ถ้ากำลังกลับเข้าห้อง */
    function restoreSession() {
        let sess = null;
        try { sess = JSON.parse(sessionStorage.getItem(SESSION_KEY)); } catch (e) { sess = null; }
        if (!sess || !sess.roomId) return false;

        selectedGameMode = sess.mode;
        currentRoomId = sess.roomId;
        myPlayerNumber = sess.player;

        // ฟังห้องก่อน แล้วค่อยดึงสถานะ จะได้ไม่พลาดข้อความที่มาระหว่างนั้น
        openRoom(sess.roomId, async () => {
            let snap;
            try {
                const r = await fetch('/api/rooms/' + encodeURIComponent(sess.roomId));
                if (!r.ok) throw new Error('room not found');
                snap = await r.json();
            } catch (e) {
                leaveRoom();
                showScreen('startScreen');
                alert("ห้องเดิมไม่มีแล้ว (Server อาจถูกรีสตาร์ท) กรุณาเริ่มเกมใหม่");
                return;
            }
            await configReady;

            if (snap.state) {
                // แมตช์เริ่มแล้ว (หรือจบแล้ว) => กลับไปหน้าเกม / หน้าสรุปผล
                enterGameScreen(Object.assign({}, snap.state, { status: 'START_MATCH', message: null }));
                logEvent(`Reconnected to room ${sess.roomId}`, "sys");
                return;
            }
            if (selectedGameMode === 'pvp' && !snap.guestJoined) {
                // Player 1 ยังรอเพื่อนเข้าห้อง
                document.getElementById('roomCodeDisplay').innerText = sess.roomId;
                showScreen('waitingScreen');
                return;
            }
            if (selectedGameMode === 'pvp' && snap.proposedKinds) {
                proposedKinds = snap.proposedKinds;
                setupStage = (myPlayerNumber === 2) ? 'review' : 'sent';
            } else {
                setupStage = (selectedGameMode === 'pvp' && myPlayerNumber === 2) ? 'waiting' : 'edit';
            }
            showScreen('setupScreen');
        });
        return true;
    }

    // ป้องกันข้อความจากผู้เล่นอีกฝั่ง (ชื่อ/กลยุทธ์) ถูกตีความเป็น HTML
    function escapeHtml(text) {
        return String(text)
            .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
    }

    // ===================== การเชื่อมต่อ =====================

    let resolveConnected;
    const connected = new Promise(resolve => { resolveConnected = resolve; });

    function connect() {
        const socket = new SockJS('/ws-game');
        stompClient = Stomp.over(socket);
        stompClient.debug = null; // ปิด log ของ STOMP
        stompClient.connect({}, function () { resolveConnected(); });
    }
    connect(); // เชื่อมต่อทันทีที่เปิดหน้าเว็บ

    // ส่งข้อความหลังเชื่อมต่อเสร็จเท่านั้น
    function send(destination, payload) {
        connected.then(() => stompClient.send(destination, {}, JSON.stringify(payload)));
    }

    // ===================== เลือกโหมด / ห้อง =====================

    function selectMode(mode) {
        selectedGameMode = mode;
        if (mode === 'pvp') {
            showScreen('joinRoomScreen');
        } else {
            // เล่นกับบอท / บอทสู้กัน: สร้างห้องบน Server ทันที เราเป็นคนตั้งค่าชนิดมินเนี่ยน
            currentRoomId = 'LOCAL-' + Math.random().toString(36).substring(2, 8).toUpperCase();
            myPlayerNumber = (mode === 'pve') ? 1 : 0;
            setupStage = 'edit';
            createPending = true;
            openRoom(currentRoomId, () => send("/app/create-room", { roomId: currentRoomId, mode: MODE_TO_SERVER[mode] }));
            goSetup();
        }
    }

    function hostGame() {
        const code = Math.random().toString(36).substring(2, 8).toUpperCase();
        currentRoomId = code;
        myPlayerNumber = 1;
        setupStage = 'edit';

        document.getElementById('roomCodeDisplay').innerText = code;
        showScreen('waitingScreen');
        createPending = true;
        openRoom(code, () => send("/app/create-room", { roomId: code, mode: MODE_TO_SERVER.pvp }));
    }

    function joinGame() {
        const codeInput = document.getElementById('roomCodeInput');
        const code = codeInput.value.trim().toUpperCase();
        if (!code) {
            alert("กรุณากรอกรหัสห้อง");
            return;
        }

        currentRoomId = code;
        myPlayerNumber = 2;
        setupStage = 'waiting';
        joinPending = true;
        openRoom(code, () => send("/app/join-room", { roomId: code }));
    }

    // ฟังข้อความของห้อง (ครั้งเดียวต่อห้อง) แล้วค่อยส่งคำขอแรก
    let roomSubscription = null;
    function openRoom(roomId, afterSubscribe) {
        saveSession();
        connected.then(() => {
            if (roomSubscription) roomSubscription.unsubscribe();
            roomSubscription = stompClient.subscribe('/topic/room/' + roomId, onRoomMessage);
            afterSubscribe();
        });
    }

    function onRoomMessage(message) {
        const res = JSON.parse(message.body);

        switch (res.status) {
            case "ROOM_CREATED":
                createPending = false;
                break;
            case "ROOM_TAKEN":
                // รหัสห้องที่สุ่มได้ซ้ำกับห้องที่มีอยู่ ให้สุ่มรหัสใหม่ (คนที่อยู่ในห้องเดิมไม่ต้องทำอะไร)
                if (!createPending) break;
                createPending = false;
                if (selectedGameMode === 'pvp') hostGame();
                else selectMode(selectedGameMode);
                break;
            case "START_SETUP":
                if (myPlayerNumber === 2 && !joinPending) break; // คนอื่นเข้าห้อง ไม่เกี่ยวกับเรา
                joinPending = false;
                setupStage = (myPlayerNumber === 1) ? 'edit' : 'waiting';
                showScreen('setupScreen');
                break;
            case "INVALID_CODE":
                if (!joinPending) break;
                leaveRoom();
                alert("รหัสห้องไม่ถูกต้อง!");
                break;
            case "ROOM_FULL":
                // ส่งถึงทุกคนในห้อง แต่มีผลเฉพาะคนที่กำลังขอเข้า
                if (!joinPending) break;
                leaveRoom();
                alert("ห้องนี้เต็มแล้ว!");
                break;
            case "KINDS_PROPOSED":
                proposedKinds = res.kinds;
                if (myPlayerNumber === 2) {
                    setupStage = 'review';
                    applySetupView();
                    alert("Player 1 setup เสร็จแล้ว ตรวจสอบแล้วกด START MATCH");
                } else {
                    setupStage = 'sent';
                    applySetupView();
                }
                break;
            case "START_MATCH":
                enterGameScreen(res);
                break;
            case "UPDATE_STATE":
                applyState(res);
                break;
            case "ERROR":
                // Server ปฏิเสธคำสั่ง (ผิดกติกา) แสดงเฉพาะคนที่ส่งคำสั่งนั้น
                if (selectedGameMode !== 'pvp' || res.player === myPlayerNumber) {
                    if (state) updateUI();   // คืนสถานะปุ่ม (เช่น End Turn) หลังถูกปฏิเสธ
                    alert(res.message);
                    if (setupStage === 'sent' && !state) {   // ส่ง setup แล้วถูกปฏิเสธ ให้แก้ใหม่
                        setupStage = 'edit';
                        applySetupView();
                    }
                }
                break;
        }
    }

    // ===================== หน้าจอ =====================

    // ฟังก์ชันเปลี่ยนหน้าจอ
    function showScreen(id) {
        document.querySelectorAll('.screen').forEach(s => s.classList.remove('active'));
        document.getElementById(id).classList.add('active');
        if (id === 'setupScreen') applySetupView();
    }

    function goSetup() {
        showScreen('setupScreen');
    }

    function goBackFromSetup() {
        leaveRoom(); // ออกจากห้อง รีเฟรชแล้วจะไม่กลับเข้ามาอีก
        if (selectedGameMode === 'pvp') {
            showScreen('joinRoomScreen');
        } else {
            showScreen('modeScreen');
        }
    }

    // ===================== Setup (ตกลงชนิดมินเนี่ยนร่วมกัน) =====================

    // จัดหน้าจอ setup ตามขั้นตอนปัจจุบัน
    function applySetupView() {
        const waitingBox = document.getElementById('setupWaitingMessage');
        const formContainer = document.getElementById('setupFormContainer');
        const waitingText = document.getElementById('waitingText');
        const readyBtn = document.getElementById('setupReadyBtn');
        const startBtn = document.getElementById('startMatchBtn');
        const typeCount = document.getElementById('typeCount');

        const showForm = (setupStage === 'edit' || setupStage === 'review');
        waitingBox.style.display = showForm ? 'none' : 'block';
        formContainer.style.display = showForm ? 'block' : 'none';

        if (setupStage === 'waiting') waitingText.innerText = "Waiting for Player 1 to setup...";
        if (setupStage === 'sent') waitingText.innerText = (selectedGameMode === 'pvp')
            ? "Sent! Waiting for Player 2 to confirm..."
            : "Starting match...";

        // duel: P1 ใช้ปุ่ม Confirm & Send, P2 ใช้ START MATCH ยืนยัน / โหมดอื่นใช้ START MATCH
        const useReadyBtn = (selectedGameMode === 'pvp' && setupStage === 'edit');
        readyBtn.style.display = useReadyBtn ? 'inline-block' : 'none';
        startBtn.style.display = useReadyBtn ? 'none' : 'inline-block';

        if (setupStage === 'review' && proposedKinds) {
            typeCount.value = String(proposedKinds.length);
            typeCount.disabled = true;
        } else {
            typeCount.disabled = false;
        }
        if (showForm) renderMinionForms();
    }

    function renderMinionForms() {
        const reviewing = (setupStage === 'review' && proposedKinds);
        const count = reviewing ? proposedKinds.length : parseInt(document.getElementById("typeCount").value);
        const container = document.getElementById("minionForms");
        container.innerHTML = "";

        for (let i = 1; i <= count; i++) {
            let arch = archetypes[i-1] || { icon: "🤖", name: `Type ${i}`, def: "1", color: "#94a3b8", desc: "Minion พื้นฐาน" };
            let savedName, savedDef, currentStrategy;
            if (reviewing) {
                // P2 เห็นค่าที่ P1 ตั้ง (แก้ไม่ได้)
                savedName = proposedKinds[i-1].name;
                savedDef = proposedKinds[i-1].defense;
                currentStrategy = proposedKinds[i-1].strategy;
            } else {
                savedName = localStorage.getItem(`minionName_${i}`) || arch.name;
                savedDef = parseInt(localStorage.getItem(`minionDef_${i}`));
                if (isNaN(savedDef) || savedDef < 0) savedDef = arch.def; // ค่าเก่าที่เป็นทศนิยม/ผิด ใช้ค่าเริ่มต้นแทน
                currentStrategy = minionStrategies[i] || defaultStrategy;
            }
            const lock = reviewing ? 'disabled' : '';

            container.innerHTML += `
            <div class="card" style="text-align: left; padding: 20px; position: relative; overflow: hidden;">
                <div style="position: absolute; top: 0; left: 0; width: 100%; height: 5px; background: ${arch.color};"></div>
                <div style="display: flex; align-items: center; margin-bottom: 15px; border-bottom: 1px solid rgba(255,255,255,0.1); padding-bottom: 10px;">
                    <div style="font-size: 36px; margin-right: 15px; filter: drop-shadow(0 0 5px ${arch.color});">${arch.icon}</div>
                    <div>
                        <h3 style="margin: 0; color: ${arch.color};">Minion Type ${i}</h3>
                        <p style="margin: 0; font-size: 11px; color: #cbd5f5;">${arch.desc}</p>
                    </div>
                </div>

                <label style="font-size: 13px; color: #94a3b8;">Custom Name:</label><br>
                <input type="text" id="name-${i}" value="${escapeHtml(savedName)}" style="width: 90%; background: rgba(0,0,0,0.3); color: white;" onchange="saveConfig(${i})" ${lock}><br>

                <label style="font-size: 13px; color: #94a3b8;">Defense Factor:</label><br>
                <input type="number" id="def-${i}" step="1" min="0" value="${escapeHtml(savedDef)}" style="width: 90%; background: rgba(0,0,0,0.3); color: white;" onchange="saveConfig(${i})" ${lock}><br>

                <div id="uploadBox-${i}" style="display:none; margin-top: 10px; background: rgba(0,0,0,0.4); padding: 10px; border-radius: 6px; border: 1px dashed #334155;">
                    <label style="font-size: 12px; color: #fbbf24;">Upload Custom Strategy (.txt):</label>
                    <input type="file" id="file-${i}" accept=".txt" onchange="handleFileUpload(event, ${i})" style="width: 100%; font-size: 11px; margin-top: 5px; color: white;">
                </div>

                <span id="status-${i}" style="color: #4ade80; font-size: 11px; display: block; margin-top: 8px;">${reviewing ? "✅ Strategy from Player 1" : (currentStrategy === defaultStrategy ? "✅ Default Strategy Loaded" : "✅ Custom Strategy Loaded")}</span>

                <div style="text-align: center; margin-top: 15px; display: flex; gap: 5px;">
                    <button onclick="toggleUploadBox(${i})" style="flex: 1; padding: 8px; font-size: 11px; background: #475569; margin: 0; border-radius: 6px;" ${lock}>
                        ✏️ Edit
                    </button>
                    <button onclick="togglePreview(${i})" style="flex: 2; padding: 8px; font-size: 11px; background: #334155; margin: 0; border-radius: 6px;">
                        🔍 Check Strategy
                    </button>
                </div>
                <textarea id="preview-${i}" style="display:none; width: 85%; height: 100px; margin: 10px auto 0; background: #020617; color: #4ade80; font-family: monospace; font-size: 10px; padding: 10px; border-radius: 5px; resize: vertical; border: 1px solid #1e293b;" readonly>${escapeHtml(currentStrategy)}</textarea>
            </div>`;
        }
    }

    function toggleUploadBox(index) {
        const uploadBox = document.getElementById(`uploadBox-${index}`);
        if (uploadBox.style.display === "none") {
            uploadBox.style.display = "block";
        } else {
            uploadBox.style.display = "none";
        }
    }

    function handleFileUpload(event, index) {
        const file = event.target.files[0];
        const statusSpan = document.getElementById(`status-${index}`);
        const previewBox = document.getElementById(`preview-${index}`);

        if (!file) {
            statusSpan.innerHTML = "⚠️ Reverted to Default Strategy";
            statusSpan.style.color = "#fbbf24"; // สีเหลือง
            setStrategy(index, defaultStrategy);
            previewBox.value = defaultStrategy;
            return;
        }

        const reader = new FileReader();

        reader.onload = async function(e) {
            const content = e.target.result;

            // 1. เปลี่ยนสถานะเป็นกำลังตรวจสอบ
            statusSpan.innerHTML = "⏳ Checking syntax...";
            statusSpan.style.color = "#fbbf24";
            previewBox.value = "กำลังตรวจสอบความถูกต้องของโค้ดกับ Server...";

            try {
                // 2. ส่งข้อความไปให้ Backend ตรวจ
                const response = await fetch('/api/validate-strategy', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ script: content })
                });

                const result = await response.json();

                // 3. เช็กผลลัพธ์
                if (result.valid) {
                    setStrategy(index, content);
                    statusSpan.innerHTML = `✅ Custom Loaded: ${escapeHtml(file.name)}`;
                    statusSpan.style.color = "#4ade80"; // สีเขียว
                    previewBox.value = content;

                    // ปิดกล่องอัปโหลดอัตโนมัติเมื่อโหลดเสร็จ
                    const uploadBox = document.getElementById(`uploadBox-${index}`);
                    if (uploadBox) uploadBox.style.display = "none";

                } else {
                    // ถ้าโค้ดพัง (Syntax Error): ไม่บันทึก และแจ้งเตือน
                    setStrategy(index, defaultStrategy);
                    statusSpan.innerHTML = `❌ Syntax Error: ไฟล์ ${escapeHtml(file.name)} ใช้ไม่ได้`;
                    statusSpan.style.color = "#ef4444"; // สีแดง
                    previewBox.value = `พบข้อผิดพลาดในสคริปต์:\n${result.error}\n\n------------------------\n\nโค้ดในไฟล์ของคุณ:\n${content}`;
                }

            } catch (err) {
                // ถ้า Server ปิดอยู่ หรือ Network พัง
                console.error("Validation failed", err);
                statusSpan.innerHTML = `❌ Connection Error`;
                statusSpan.style.color = "#ef4444";
                previewBox.value = `ไม่สามารถเชื่อมต่อ Server เพื่อตรวจสอบโค้ดได้\n\nเนื้อหาไฟล์:\n${content}`;
            }
        };

        reader.readAsText(file);
    }

    function togglePreview(index) {
        const previewBox = document.getElementById(`preview-${index}`);

        if (previewBox.style.display === "none" || previewBox.style.display === "") {
            if (setupStage === 'review' && proposedKinds) {
                previewBox.value = proposedKinds[index - 1].strategy;
            } else {
                previewBox.value = minionStrategies[index] || defaultStrategy;
            }
            previewBox.style.display = "block";
        } else {
            previewBox.style.display = "none";
        }
    }

    function saveConfig(index) {
        const nameVal = document.getElementById(`name-${index}`).value;
        const defVal = document.getElementById(`def-${index}`).value;
        localStorage.setItem(`minionName_${index}`, nameVal);
        localStorage.setItem(`minionDef_${index}`, defVal);
    }

    // อ่านชนิดมินเนี่ยนจากฟอร์ม (Server ตรวจซ้ำอีกที)
    function collectKinds() {
        const count = parseInt(document.getElementById("typeCount").value);
        const result = [];
        for (let i = 1; i <= count; i++) {
            const name = document.getElementById(`name-${i}`).value.trim();
            const defText = document.getElementById(`def-${i}`).value.trim();
            if (!/^\d+$/.test(defText)) {
                alert(`Minion Type ${i}: Defense Factor ต้องเป็นจำนวนเต็มตั้งแต่ 0 ขึ้นไป`);
                return null;
            }
            result.push({ name: name, defense: parseInt(defText), strategy: minionStrategies[i] || defaultStrategy });
        }
        return result;
    }

    // duel: P1 กด Confirm & Send to P2
    function handleSetupReady() {
        const data = collectKinds();
        if (!data) return;
        setupStage = 'sent';
        applySetupView();
        send("/app/setup-kinds", { roomId: currentRoomId, player: 1, kinds: data });
    }

    // ปุ่ม START MATCH: duel = P2 ยืนยัน / โหมดอื่น = ส่งชนิดแล้วเริ่มเลย
    function startGame() {
        if (selectedGameMode === 'pvp') {
            send("/app/confirm-setup", { roomId: currentRoomId, player: 2 });
            return;
        }
        const data = collectKinds();
        if (!data) return;
        setupStage = 'sent';
        applySetupView();
        send("/app/setup-kinds", { roomId: currentRoomId, player: 1, kinds: data });
    }

    // ===================== หน้าเกม =====================

    function enterGameScreen(res) {
        kinds = res.kinds;
        state = null;
        selectedHex = null;
        buyMode = false;

        // ปุ่มแสดงราคาจาก config
        document.getElementById("buyHexBtn").innerText = `Buy Hex (${gameConfig ? gameConfig.hexPurchaseCost : '-'})`;
        document.getElementById("spawnBtn").innerText = `Spawn (${gameConfig ? gameConfig.spawnCost : '-'})`;

        // รายการชนิดที่ spawn ได้ = ชนิดที่ตกลงกันตอน setup
        const spawnSelect = document.getElementById("spawnType");
        spawnSelect.innerHTML = "";
        kinds.forEach((k, i) => {
            spawnSelect.innerHTML += `<option value="${i}">${kindIcon(k.name)} ${escapeHtml(k.name)}</option>`;
        });

        document.getElementById("logContent").innerHTML = "";
        const modeText = selectedGameMode === 'pvp' ? 'Player vs Player (Online)' : (selectedGameMode === 'pve' ? 'Player vs Bot' : 'Bot vs Bot');
        logEvent(`Mode: ${modeText}`, "sys");

        showScreen('gameScreen');
        createBoard();
        applyState(res);
    }

    function kindIcon(name) {
        const i = kinds.findIndex(k => k.name === name);
        return (i >= 0 && archetypes[i]) ? archetypes[i].icon : "🤖";
    }

    // ผู้เล่นที่หน้าจอนี้ควบคุม (0 = ไม่มี เช่น Bot vs Bot)
    function controlledPlayer() {
        if (selectedGameMode === 'pvp') return myPlayerNumber;
        if (selectedGameMode === 'pve') return 1;
        return 0;
    }

    function isMyTurn() {
        return state && !state.gameOver && controlledPlayer() !== 0 && state.currentPlayer === controlledPlayer();
    }

    // วาดทุกอย่างใหม่จากสถานะที่ Server ส่งมา
    function applyState(s) {
        const prev = state;
        state = s;

        if (s.message) logEvent(s.message, s.message.startsWith("Player 1") ? 1 : (s.message.startsWith("Player 2") ? 2 : "sys"));
        if (!prev || prev.round !== s.round || prev.currentPlayer !== s.currentPlayer || prev.phase !== s.phase) {
            if (!s.gameOver) {
                if (s.phase === 'SETUP') {
                    logEvent(`Player ${s.currentPlayer}'s Turn (Free Spawn)`, s.currentPlayer);
                } else {
                    if (!prev || prev.round !== s.round) logEvent(`--- Round ${s.round} ---`, "sys");
                    logEvent(`Player ${s.currentPlayer}'s Turn`, s.currentPlayer);
                }
            }
        }

        redrawZones(s.spawnable);
        redrawBoard(s.minions);

        // ช่องที่เลือกไว้ถูกใช้ไปแล้ว หรือเปลี่ยนเทิร์น => ยกเลิกการเลือก
        if (selectedHex && (selectedHex.classList.contains("p1") || selectedHex.classList.contains("p2") || !isMyTurn())) {
            selectedHex.classList.remove("selected");
            selectedHex = null;
        }
        if (buyMode && !canBuyHex()) buyMode = false;

        updateUI();

        if (s.gameOver) {
            triggerEndgame(s.winner, s.reason);
        }
    }

    function canBuyHex() {
        return isMyTurn() && state.phase === 'PLAYING' && !state.hasBoughtHex && !state.hasSpawned;
    }

    function canSpawn() {
        return isMyTurn() && !state.hasSpawned;
    }

    function updateUI() {
        const s = state;
        const playerSpan = document.getElementById("player");
        playerSpan.textContent = s.currentPlayer;
        playerSpan.className = s.currentPlayer === 1 ? "text-p1" : "text-p2";

        document.getElementById("roundNumber").textContent = (s.phase === 'SETUP') ? 'Setup' : s.round;

        // แสดงงบของผู้เล่นที่กำลังเล่น
        document.getElementById("p1-budget-text").innerText = s.players[0].budget;
        document.getElementById("p2-budget-text").innerText = s.players[1].budget;
        document.getElementById("p1-area").style.display = (s.currentPlayer === 1) ? "block" : "none";
        document.getElementById("p2-area").style.display = (s.currentPlayer === 2) ? "block" : "none";

        // ปุ่มซื้อ hex: ส้ม = กำลังเลือกช่อง, เทาจาง = ใช้ไม่ได้
        const buyBtn = document.getElementById("buyHexBtn");
        if (buyMode) {
            buyBtn.style.background = "orange";
            buyBtn.style.opacity = "1";
        } else if (canBuyHex()) {
            buyBtn.style.background = "linear-gradient(145deg, #6366f1, #4f46e5)";
            buyBtn.style.opacity = "1";
        } else {
            buyBtn.style.background = "gray";
            buyBtn.style.opacity = "0.5";
        }

        document.getElementById("spawnBtn").style.opacity = canSpawn() ? "1" : "0.5";

        // ปุ่มจบเทิร์นกดได้เฉพาะตอนเป็นเทิร์นของเรา
        const endTurnBtn = document.getElementById("endTurnBtn");
        endTurnBtn.disabled = !isMyTurn();
        endTurnBtn.style.opacity = isMyTurn() ? "1" : "0.5";
        endTurnBtn.style.pointerEvents = isMyTurn() ? "" : "none"; // ไม่ลอยขึ้นตอน hover เมื่อกดไม่ได้
    }

    function createBoard() {
        const board = document.getElementById("board");
        board.innerHTML = "";

        const size = (gameConfig && gameConfig.boardSize) ? gameConfig.boardSize : 8;
        const rows = size;
        const cols = size;
        const hexWidth = 60;
        const hexHeight = 52;
        const horizontalSpacing = hexWidth * 0.75;
        const verticalSpacing = hexHeight;
        const offsetX = 40;
        const offsetY = 9;

        for (let r = 0; r < rows; r++) {
            for (let c = 0; c < cols; c++) {
                const hex = document.createElement("div");
                hex.className = "hex";
                hex.dataset.row = r;
                hex.dataset.col = c;

                const left = c * horizontalSpacing + offsetX;
                const top = r * verticalSpacing + (c % 2 === 0 ? hexHeight / 2 : 0) + offsetY;

                hex.style.left = left + "px";
                hex.style.top = top + "px";

                hex.innerHTML = `
                    <span style="position: absolute; top: 4px; font-size: 9px; color: rgba(0,0,0,0.6); pointer-events: none; font-weight: bold;">${r+1},${c+1}</span>
                    <div class="hex-content" style="width: 100%; height: 100%; display: flex; flex-direction: column; align-items: center; justify-content: center; pointer-events: none;"></div>
                `;

                hex.addEventListener("click", () => selectHex(hex));
                board.appendChild(hex);
            }
        }
        board.style.width = (cols * horizontalSpacing) + (hexWidth * 0.25) + (offsetX * 2) + "px";
        board.style.height = (rows * verticalSpacing) + (hexHeight / 2) + (offsetY * 2) + "px";
    }

    function hexAt(r, c) {
        return document.querySelector(`.hex[data-row="${r}"][data-col="${c}"]`);
    }

    // พื้นที่ spawn ของแต่ละคน (รวมช่องที่ซื้อเพิ่ม) จาก Server
    function redrawZones(spawnable) {
        document.querySelectorAll('.hex').forEach(hex => hex.classList.remove('green-zone', 'red-zone'));
        (spawnable || []).forEach(h => {
            const hex = hexAt(h.r, h.c);
            if (hex) hex.classList.add(h.owner === 1 ? 'green-zone' : 'red-zone');
        });
    }

    // ล้างมินเนี่ยนเก่า แล้ววาดตามตำแหน่งปัจจุบันจาก Server
    function redrawBoard(minionList) {
        document.querySelectorAll('.hex').forEach(hex => {
            hex.classList.remove('p1', 'p2');
            hex.title = '';   // ช่องว่างแล้ว ไม่ต้องโชว์ข้อมูลมินเนี่ยนตัวเก่า
            const content = hex.querySelector('.hex-content');
            if (content) content.innerHTML = '';
        });

        (minionList || []).forEach(m => {
            const hex = hexAt(m.r, m.c);
            if (!hex) return;
            hex.classList.add(m.owner === 1 ? 'p1' : 'p2');
            hex.title = `${m.type} (Player ${m.owner}) HP ${m.hp} DEF ${m.def}`;
            hex.querySelector('.hex-content').innerHTML = `
                <span style="font-size: 20px; margin-top: 8px;">${kindIcon(m.type)}</span>
                <div style="background: rgba(0,0,0,0.7); border-radius: 4px; padding: 1px 4px; margin-top: -2px;">
                    <span class="hp-val" style="font-size: 9px; color: ${m.owner === 1 ? '#10b981' : '#ef4444'};">${m.hp}</span>
                </div>
            `;
        });
    }

    function toggleBuyMode() {
        if (!state) return;
        if (!isMyTurn()) return alert("It's not your turn.");
        if (state.phase === 'SETUP') return alert("Setup Phase: You can only spawn your free minion. Buying hexes is not allowed yet!");
        if (state.hasBoughtHex) return alert("You have already bought a Hex this turn!");
        if (state.hasSpawned) return alert("Buy a hex before spawning, not after.");

        buyMode = !buyMode;
        logEvent(buyMode ? `Buy mode activated.` : `Buy mode deactivated.`, "sys");
        updateUI();
    }

    function selectHex(hex) {
        const r = parseInt(hex.dataset.row);
        const c = parseInt(hex.dataset.col);

        if (buyMode) {
            // Server ตรวจว่าซื้อได้ไหม (ติดพื้นที่เดิม, งบพอ ฯลฯ)
            buyMode = false;
            updateUI();
            send("/app/buy-hex", { roomId: currentRoomId, player: controlledPlayer(), r: r, c: c });
            return;
        }

        if (selectedHex) selectedHex.classList.remove("selected");
        selectedHex = hex;
        hex.classList.add("selected");
    }

    function spawnMinion() {
        if (!state) return;
        if (!isMyTurn()) return alert("It's not your turn.");
        if (state.hasSpawned) return alert("You can only spawn 1 Minion per turn!");
        if (!selectedHex) return alert("Select a hex in your zone first.");

        const kind = kinds[parseInt(document.getElementById("spawnType").value)];
        send("/app/spawn-minion", {
            roomId: currentRoomId,
            player: controlledPlayer(),
            typeName: kind.name,
            r: parseInt(selectedHex.dataset.row),
            c: parseInt(selectedHex.dataset.col)
        });
    }

    function endTurn() {
        if (!state) return;
        const endTurnBtn = document.getElementById("endTurnBtn");
        if (endTurnBtn.disabled && isMyTurn()) return;  // ส่งไปแล้ว กำลังรอ Server (กดซ้ำ)
        if (!isMyTurn()) return alert("It's not your turn.");
        buyMode = false;
        endTurnBtn.disabled = true; // กันกดซ้ำระหว่างรอ Server
        send("/app/end-turn", { roomId: currentRoomId, player: controlledPlayer() });
    }

    function logEvent(msg, type = 'sys') {
        const logContent = document.getElementById("logContent");
        let colorClass = "text-sys";
        if (type === 1) colorClass = "text-p1";
        if (type === 2) colorClass = "text-p2";

        const time = new Date().toLocaleTimeString('en-US', { hour12: false, hour: "2-digit", minute: "2-digit", second: "2-digit" });
        logContent.innerHTML += `<div class="log-msg"><span style="color:#64748b;">[${time}]</span> <span class="${colorClass}">${escapeHtml(msg)}</span></div>`;
        logContent.scrollTop = logContent.scrollHeight;
    }

    // หน้าสรุปผล ใช้ตัวเลขจาก Server
    function triggerEndgame(winnerNum, reason) {
        const p1 = state.players[0];
        const p2 = state.players[1];

        document.getElementById("statP1Minions").innerText = p1.minionCount;
        document.getElementById("statP1HP").innerText = p1.totalHp;
        document.getElementById("statP1Budget").innerText = p1.budget;
        document.getElementById("statP2Minions").innerText = p2.minionCount;
        document.getElementById("statP2HP").innerText = p2.totalHp;
        document.getElementById("statP2Budget").innerText = p2.budget;

        document.getElementById("winReason").innerText = reason;
        const winnerText = document.getElementById("winnerText");

        if (winnerNum === 1) {
            winnerText.innerText = "🏆 PLAYER 1 WINS!";
            winnerText.style.color = "#4ade80";
        } else if (winnerNum === 2) {
            winnerText.innerText = "🏆 PLAYER 2 WINS!";
            winnerText.style.color = "#f87171";
        } else {
            winnerText.innerText = "🤝 IT'S A TIE!";
            winnerText.style.color = "#94a3b8";
        }

        showScreen('endgameScreen');
    }
