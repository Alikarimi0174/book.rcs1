import test from 'node:test';
import assert from 'node:assert/strict';
import os from 'node:os';
import path from 'node:path';
import fs from 'node:fs';
import crypto from 'node:crypto';
import { createAppServer } from '../src/server.mjs';

function makeValidNationalCode(prefix9) {
  let sum = 0;
  for (let i = 0; i < 9; i++) {
    sum += Number(prefix9[i]) * (10 - i);
  }
  const rem = sum % 11;
  const check = rem < 2 ? rem : 11 - rem;
  return `${prefix9}${check}`;
}

async function startEphemeralServer() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'mtdev-api-test-'));
  const { server, db } = createAppServer({
    dbPath: path.join(tmpDir, 'test.sqlite'),
    storageDir: path.join(tmpDir, 'storage')
  });
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const addr = server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;
  return {
    baseUrl,
    close: async () => {
      db.close();
      await new Promise((resolve) => server.close(resolve));
      fs.rmSync(tmpDir, { recursive: true, force: true });
    }
  };
}

test('Full-stack acceptance: unified auth, RBAC, multipart upload, shared exams, idempotent sync, and 409 conflicts', async () => {
  const srv = await startEphemeralServer();
  try {
    const instructorCode = makeValidNationalCode('001234567');
    const traineeCode = makeValidNationalCode('002345678');

    // 1. Register Instructor from Android & verify login works seamlessly for Web
    const regInstructor = await fetch(`${srv.baseUrl}/api/auth/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        nationalCode: instructorCode,
        mobileNumber: '09123456789',
        fullName: 'علی اکبر کریمی',
        birthPlace: 'تهران',
        activityProvince: 'تهران',
        role: 'INSTRUCTOR',
        licenseId: 'INS-9901'
      })
    });
    assert.equal(regInstructor.status, 201);
    const instData = await regInstructor.json();
    assert.equal(instData.success, true);
    assert.ok(instData.token);
    assert.ok(instData.refreshToken);

    // Register Trainee & verify role enforcement + token refresh
    const regTrainee = await fetch(`${srv.baseUrl}/api/auth/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        nationalCode: traineeCode,
        mobileNumber: '09016348994',
        fullName: 'سارا محمدی',
        birthPlace: 'اصفهان',
        activityProvince: 'تهران',
        role: 'STUDENT'
      })
    });
    assert.equal(regTrainee.status, 201);
    const traineeData = await regTrainee.json();
    assert.ok(traineeData.token);

    // Refresh token rotation
    const refreshRes = await fetch(`${srv.baseUrl}/api/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: traineeData.refreshToken })
    });
    assert.equal(refreshRes.status, 200);
    const refreshed = await refreshRes.json();
    assert.ok(refreshed.token);
    const traineeToken = refreshed.token;

    // Login using same credentials on Web
    const loginWeb = await fetch(`${srv.baseUrl}/api/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        nationalCode: traineeCode,
        mobileNumber: '09016348994',
        role: 'STUDENT'
      })
    });
    assert.equal(loginWeb.status, 200);

    // Trainee cannot create course (403 Forbidden)
    const forbiddenCourse = await fetch(`${srv.baseUrl}/api/courses`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${traineeToken}`
      },
      body: JSON.stringify({ title: 'Unauthorized', shortDesc: 'Nope', category: 'عمومی' })
    });
    assert.equal(forbiddenCourse.status, 403);

    // 2. Instructor creates Course, Quiz, and Multipart PDF Resource
    const courseRes = await fetch(`${srv.baseUrl}/api/courses`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${instData.token}`
      },
      body: JSON.stringify({
        id: 'crs_sync_test',
        title: 'دوره تخصصی تریاژ و امداد در حوادث جاده‌ای',
        shortDesc: 'آموزش ارزیابی سریع مصدومین تصادف',
        category: 'تروما و خونریزی',
        points: 90,
        overview: 'استاندارد تریاژ START',
        steps: ['ارزیابی صحنه', 'کنترل راه هوایی', 'توقف خونریزی']
      })
    });
    assert.equal(courseRes.status, 201);

    const quizRes = await fetch(`${srv.baseUrl}/api/quizzes`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${instData.token}`
      },
      body: JSON.stringify({
        id: 'quiz_road_triage',
        title: 'آزمون تریاژ جاده‌ای',
        scope: 'NATIONWIDE',
        questions: [
          { id: 1, questionText: 'اولویت اول تریاژ؟', options: ['تنفس', 'سن'], correctOptionIndex: 0 },
          { id: 2, questionText: 'کد قرمز یعنی؟', options: ['فوری', 'تاخیری'], correctOptionIndex: 0 }
        ]
      })
    });
    assert.equal(quizRes.status, 201);

    // Multipart resource upload with verifiable SHA-256
    const fileContent = Buffer.from('%PDF-1.4 Hilal Ahmar Guide Sample Content', 'utf8');
    const expectedSha = crypto.createHash('sha256').update(fileContent).digest('hex');
    const boundary = '----MtDevTestBoundary789';
    const metaJson = JSON.stringify({
      id: 'res_pdf_1',
      title: 'جزوه تریاژ مصدومین',
      description: 'فایل راهنمای تریاژ',
      province: 'تهران',
      scope: 'NATIONWIDE',
      fileType: 'PDF',
      fileName: 'triage-guide.pdf',
      allowDownload: true
    });
    const multipartBody = Buffer.concat([
      Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="metadata"\r\nContent-Type: application/json\r\n\r\n${metaJson}\r\n`),
      Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="file"; filename="triage-guide.pdf"\r\nContent-Type: application/pdf\r\n\r\n`),
      fileContent,
      Buffer.from(`\r\n--${boundary}--\r\n`)
    ]);

    const uploadRes = await fetch(`${srv.baseUrl}/api/resources`, {
      method: 'POST',
      headers: {
        'Content-Type': `multipart/form-data; boundary=${boundary}`,
        Authorization: `Bearer ${instData.token}`
      },
      body: multipartBody
    });
    assert.equal(uploadRes.status, 201);
    const uploadedDto = await uploadRes.json();
    assert.equal(uploadedDto.checksumSha256, expectedSha);

    // Verify metadata + signed download URL works
    const metaRes = await fetch(`${srv.baseUrl}/api/files/${uploadedDto.fileId}/metadata`);
    assert.equal(metaRes.status, 200);
    const metaDto = await metaRes.json();
    assert.equal(metaDto.checksumSha256, expectedSha);
    assert.ok(metaDto.downloadUrl.includes('token='));

    const dlRes = await fetch(`${srv.baseUrl}${metaDto.downloadUrl}`);
    assert.equal(dlRes.status, 200);
    const downloadedBuf = Buffer.from(await dlRes.arrayBuffer());
    assert.deepEqual(downloadedBuf, fileContent);

    // 3. Trainee submits quiz attempt on Web & checks shared Report Card
    const submitRes = await fetch(`${srv.baseUrl}/api/quizzes/quiz_road_triage/submit`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${traineeToken}`
      },
      body: JSON.stringify({
        attemptUuid: 'att_web_001',
        answers: { '1': 0, '2': 0 },
        platform: 'WEB',
        completedAt: Date.now()
      })
    });
    assert.equal(submitRes.status, 200);
    const attemptDto = await submitRes.json();
    assert.equal(attemptDto.scorePercentage, 100);
    assert.equal(attemptDto.passed, true);

    const attemptsListRes = await fetch(`${srv.baseUrl}/api/users/${traineeCode}/attempts`, {
      headers: { Authorization: `Bearer ${traineeToken}` }
    });
    assert.equal(attemptsListRes.status, 200);
    const attemptsList = await attemptsListRes.json();
    assert.equal(attemptsList.length, 1);
    assert.equal(attemptsList[0].id, 'att_web_001');

    // 4. Incremental sync pull returns created course, quiz, resource, and attempt
    const pullRes = await fetch(`${srv.baseUrl}/api/sync/pull?since=0`, {
      headers: { Authorization: `Bearer ${traineeToken}` }
    });
    assert.equal(pullRes.status, 200);
    const pullPayload = await pullRes.json();
    assert.ok(pullPayload.courses.some((c) => c.id === 'crs_sync_test'));
    assert.ok(pullPayload.quizzes.some((q) => q.id === 'quiz_road_triage'));
    assert.ok(pullPayload.resources.some((r) => r.id === 'res_pdf_1'));
    assert.ok(pullPayload.attempts.some((a) => a.id === 'att_web_001'));

    // 5. Idempotent Push + 409 Conflict Check
    const pushReqId = 'req-idemp-100';
    const pushBody = {
      requestId: pushReqId,
      clientPlatform: 'ANDROID',
      changes: [
        {
          entityType: 'QUIZ',
          uuid: 'quiz_offline_android_1',
          operationType: 'INSERT',
          version: 1,
          lastModified: Date.now(),
          payloadJson: JSON.stringify({
            id: 'quiz_offline_android_1',
            title: 'آزمون آفلاین اندروید',
            description: 'ساخته شده در حالت آفلاین',
            scope: 'NATIONWIDE',
            questionsJson: JSON.stringify([
              { id: 1, questionText: 'شماره هلال احمر؟', options: ['112', '110'], correctOptionIndex: 0 }
            ])
          })
        }
      ]
    };

    const push1 = await fetch(`${srv.baseUrl}/api/sync/push`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${instData.token}` },
      body: JSON.stringify(pushBody)
    });
    assert.equal(push1.status, 200);
    const push1Json = await push1.json();
    assert.equal(push1Json.applied.length, 1);

    // Repeat identical push with same requestId -> idempotent success without duplicating
    const push2 = await fetch(`${srv.baseUrl}/api/sync/push`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${instData.token}` },
      body: JSON.stringify(pushBody)
    });
    assert.equal(push2.status, 200);
    const push2Json = await push2.json();
    assert.deepEqual(push2Json.applied, push1Json.applied);

    // Update quiz via PUT to bump version to 2, then push stale version=1 -> 409 Conflict!
    const updateQuiz = await fetch(`${srv.baseUrl}/api/quizzes/quiz_offline_android_1`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${instData.token}` },
      body: JSON.stringify({ title: 'آزمون ویرایش‌شده در وب' })
    });
    assert.equal(updateQuiz.status, 200);

    const stalePush = await fetch(`${srv.baseUrl}/api/sync/push`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${instData.token}` },
      body: JSON.stringify({
        requestId: 'req-conflict-200',
        clientPlatform: 'ANDROID',
        changes: [
          {
            entityType: 'QUIZ',
            uuid: 'quiz_offline_android_1',
            operationType: 'UPDATE',
            version: 1,
            lastModified: Date.now(),
            payloadJson: JSON.stringify({ id: 'quiz_offline_android_1', title: 'تغییر قدیمی اندروید' })
          }
        ]
      })
    });
    assert.equal(stalePush.status, 409);
    const conflictBody = await stalePush.json();
    assert.equal(conflictBody.conflicts.length, 1);
    assert.equal(conflictBody.conflicts[0].serverVersion, 2);

    // 6. Soft-delete course -> propagates through sync/pull with isDeleted=true
    const delCourse = await fetch(`${srv.baseUrl}/api/courses/crs_sync_test`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${instData.token}` }
    });
    assert.equal(delCourse.status, 204);

    const pullAfterDel = await fetch(`${srv.baseUrl}/api/sync/pull?since=0`, {
      headers: { Authorization: `Bearer ${traineeToken}` }
    });
    const afterDelData = await pullAfterDel.json();
    const deletedCourse = afterDelData.courses.find((c) => c.id === 'crs_sync_test');
    assert.equal(deletedCourse.isDeleted, true);
  } finally {
    await srv.close();
  }
});
