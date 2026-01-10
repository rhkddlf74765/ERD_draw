const express = require('express');
const cors = require('cors');
const app = express();
const PORT = 3000;

// 미들웨어 설정
app.use(cors()); // 브라우저 보안 정책(CORS) 허용
app.use(express.json()); // JSON 데이터 파싱

// API 엔드포인트
app.post('/api/save', (req, res) => {
    const receivedData = req.body.data;

    console.log("================================");
    console.log("📩 새 데이터 수신:", new Date().toLocaleString());
    console.log("내용:", receivedData);
    console.log("개수:", receivedData.length, "개");
    console.log("================================");

    // 성공 응답 전송
    res.status(200).json({
        status: "success",
        message: `${receivedData.length}개의 데이터가 저장되었습니다.`
    });
});

app.listen(PORT, () => {
    console.log(`✅ 서버 대기 중: http://localhost:${PORT}`);
});