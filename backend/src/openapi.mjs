export function buildOpenApiSpec(baseUrl = 'https://mt-dev.ir') {
  return {
    openapi: '3.0.3',
    info: {
      title: 'Helal Ahmar First-Aid Unified API (mt-dev.ir)',
      version: '2.0.0',
      description:
        'Unified REST API supporting the Helal Ahmar Android app and app.mt-dev.ir web PWA with bidirectional Room sync, exams, and signed media delivery.'
    },
    servers: [
      { url: `${baseUrl}/api`, description: 'Production API (mt-dev.ir)' },
      { url: 'http://localhost:3000/api', description: 'Local Development' }
    ],
    components: {
      securitySchemes: {
        bearerAuth: {
          type: 'http',
          scheme: 'bearer',
          bearerFormat: 'JWT'
        }
      }
    },
    paths: {
      '/health': { get: { summary: 'Health Check', responses: { '200': { description: 'OK' } } } },
      '/auth/register': { post: { summary: 'Register Trainee or Instructor', responses: { '201': { description: 'Registered' } } } },
      '/auth/login': { post: { summary: 'Login with National Code & Mobile', responses: { '200': { description: 'Authenticated' } } } },
      '/auth/refresh': { post: { summary: 'Rotate Refresh Token', responses: { '200': { description: 'Refreshed' } } } },
      '/auth/me': { get: { summary: 'Get Current Authenticated Profile', security: [{ bearerAuth: [] }], responses: { '200': { description: 'User profile' } } } },
      '/auth/profile': { put: { summary: 'Update Own Profile', security: [{ bearerAuth: [] }], responses: { '200': { description: 'Updated' } } } },
      '/categories': { get: { summary: 'List Procedure Categories', responses: { '200': { description: 'Categories' } } } },
      '/courses': {
        get: { summary: 'List Courses', responses: { '200': { description: 'Courses' } } },
        post: { summary: 'Create Course (Instructor/Admin)', security: [{ bearerAuth: [] }], responses: { '201': { description: 'Created' } } }
      },
      '/courses/{id}': {
        get: { summary: 'Get Course by ID', responses: { '200': { description: 'Course' } } },
        put: { summary: 'Update Course (Instructor/Admin)', security: [{ bearerAuth: [] }], responses: { '200': { description: 'Updated' } } },
        delete: { summary: 'Soft-Delete Course (Instructor/Admin)', security: [{ bearerAuth: [] }], responses: { '204': { description: 'Deleted' } } }
      },
      '/scenarios': {
        get: { summary: 'List Emergency Scenarios', responses: { '200': { description: 'Scenarios' } } },
        post: { summary: 'Create Scenario (Instructor/Admin)', security: [{ bearerAuth: [] }], responses: { '201': { description: 'Created' } } }
      },
      '/scenarios/{id}': {
        get: { summary: 'Get Scenario by ID', responses: { '200': { description: 'Scenario' } } },
        put: { summary: 'Update Scenario (Instructor/Admin)', security: [{ bearerAuth: [] }], responses: { '200': { description: 'Updated' } } },
        delete: { summary: 'Soft-Delete Scenario (Instructor/Admin)', security: [{ bearerAuth: [] }], responses: { '204': { description: 'Deleted' } } }
      },
      '/resources': {
        get: { summary: 'List Class Resources', responses: { '200': { description: 'Resources' } } },
        post: { summary: 'Upload Class Resource (Multipart)', security: [{ bearerAuth: [] }], responses: { '201': { description: 'Uploaded' } } }
      },
      '/centres': { get: { summary: 'List Red Crescent Centres', responses: { '200': { description: 'Centres' } } } },
      '/quizzes': {
        get: { summary: 'List Quizzes', responses: { '200': { description: 'Quizzes' } } },
        post: { summary: 'Create Quiz (Instructor/Admin)', security: [{ bearerAuth: [] }], responses: { '201': { description: 'Created' } } }
      },
      '/quizzes/{id}': {
        get: { summary: 'Get Quiz by ID', responses: { '200': { description: 'Quiz' } } },
        put: { summary: 'Update Quiz (Instructor/Admin)', security: [{ bearerAuth: [] }], responses: { '200': { description: 'Updated' } } }
      },
      '/quizzes/{id}/submit': {
        post: { summary: 'Submit Quiz Attempt', security: [{ bearerAuth: [] }], responses: { '200': { description: 'Attempt scored' } } }
      },
      '/users/{id}/attempts': {
        get: { summary: 'Get User Exam Attempts', security: [{ bearerAuth: [] }], responses: { '200': { description: 'Attempts list' } } }
      },
      '/sync/version': {
        get: { summary: 'Get Current Server Data Version', responses: { '200': { description: 'Version' } } }
      },
      '/sync/pull': {
        get: { summary: 'Incremental Pull Since Timestamp', responses: { '200': { description: 'Changed records' } } }
      },
      '/sync/push': {
        post: { summary: 'Idempotent Batch Push with 409 Conflict Detection', security: [{ bearerAuth: [] }], responses: { '200': { description: 'Applied' }, '409': { description: 'Conflict' } } }
      },
      '/files/{id}/metadata': {
        get: { summary: 'Get File Metadata & SHA-256 Checksum', responses: { '200': { description: 'Metadata' } } }
      },
      '/files/{id}/download': {
        get: { summary: 'Authenticated / Signed File Download', responses: { '200': { description: 'Binary file stream' } } }
      }
    }
  };
}
