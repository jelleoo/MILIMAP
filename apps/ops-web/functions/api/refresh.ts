import {
  handleRefreshGet,
  handleRefreshPost,
  type RefreshEnv,
} from '../../src/lib/githubRefreshCore';

interface PagesRequestContext {
  request: Request;
  env: RefreshEnv;
}

export async function onRequestGet(context: PagesRequestContext): Promise<Response> {
  return handleRefreshGet(context.request, context.env);
}

export async function onRequestPost(context: PagesRequestContext): Promise<Response> {
  return handleRefreshPost(context.request, context.env);
}
