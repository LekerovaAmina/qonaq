import { Redirect } from 'expo-router';
import { useState } from 'react';
import { View } from 'react-native';
import { api, ApiRequestError, formatKzt } from '@/api/client';
import { Badge, Button, Caption, Card, Chips, GradientCard, H1, H3, Label, Loading, Notice, replace, Row, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { formatDate } from '@/lib/format';
import { useApi } from '@/lib/useApi';

const REASON: Record<string, string> = { RUDE: 'Грубость', NOT_AS_DESCRIBED: 'Не как в описании', NO_SHOW: 'Не пришёл / отменил', UNSAFE: 'Небезопасно', OTHER: 'Другое' };
const ISSUE: Record<string, string> = { TRASH: '🗑️ Мусор', TOILET: '🚻 Туалет', OTHER: '⚠️ Другое' };

/** Админ-панель: проверка хозяев, жалобы и блокировка, проблемы в парках, выплаты */
export default function Admin() {
  const { user, signOut } = useAuth();
  const [tab, setTab] = useState('hosts');
  const [msg, setMsg] = useState<string | null>(null);
  const hosts = useApi(() => api.adminHosts(), []);
  const reports = useApi(() => api.adminReports(), []);
  const pending = useApi(() => api.adminPending(), []);
  const issues = useApi(() => api.adminIssues(), []);
  const payouts = useApi(() => api.adminPayouts(), []);
  const reviews = useApi(() => api.adminReviews(), []);
  const stats = useApi(() => api.adminStats(), []);
  if (!user) return <Redirect href={'/welcome' as never} />;
  if (user.role !== 'ADMIN') return <Redirect href={'/' as never} />;

  const act = async (fn: () => Promise<unknown>, ok: string) => {
    try { await fn(); setMsg(ok); hosts.reload(); pending.reload(); issues.reload(); payouts.reload(); reports.reload(); reviews.reload(); stats.reload(); }
    catch (e) { setMsg(e instanceof ApiRequestError ? e.message : 'Нет связи'); }
  };
  const alerts = (hosts.data ?? []).filter((h) => h.alert && !h.blocked).length;

  return (
    <Screen>
      <Row style={{ justifyContent: 'space-between' }}>
        <View><Small>Qonaq · модерация</Small><H1>Админ-панель</H1></View>
        <Button small type="ghost" title="Выйти" onPress={() => { signOut(); replace('/welcome'); }} />
      </Row>
      <GradientCard>
        <Row gap={20}>
          <Stat n={pending.data?.length} label="ждут проверки" />
          <Stat n={alerts} label="с 3+ жалобами" />
          <Stat n={(issues.data ?? []).filter((i) => i.status !== 'RESOLVED').length} label="проблем в парках" />
        </Row>
      </GradientCard>
      <Chips value={tab} onChange={setTab} items={[
        { key: 'hosts', label: 'Хозяева и гиды' }, { key: 'reports', label: 'Жалобы' },
        { key: 'pending', label: 'Проверка' }, { key: 'reviews', label: 'Отзывы' }, { key: 'stats', label: '📊 Для акимата' },
        { key: 'parks', label: 'Парки' }, { key: 'payouts', label: 'Выплаты' },
      ]} />
      {msg ? <Notice tone="success" icon="✅" text={msg} /> : null}

      {tab === 'hosts' && (hosts.loading ? <Loading /> : (hosts.data ?? []).map((h) => (
        <Card key={h.id} style={{ gap: 8, borderColor: h.alert && !h.blocked ? '#F5B3AF' : '#EEF3F8' }}>
          <Row style={{ justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <View style={{ flex: 1 }}>
              <Label>{h.fullName}</Label>
              <Small>{h.role === 'GUIDE' ? 'Гид' : 'Хозяин'} · {h.city ?? '—'} · анкет: {h.experiences}</Small>
              <Small>{h.email}</Small>
            </View>
            <Badge tone={h.reports >= 3 ? 'danger' : h.reports > 0 ? 'warning' : 'success'} label={`жалоб: ${h.reports}`} />
          </Row>
          <Row gap={6}>
            {h.blocked ? <Badge tone="danger" label="заблокирован" /> : h.verified ? <Badge tone="success" label="проверен" /> : <Badge tone="warning" label="не проверен" />}
            {h.payoutDetails ? <Badge tone="primary" label="реквизиты есть" /> : <Badge tone="ink" label="нет реквизитов" />}
          </Row>
          {h.blocked && h.blockedReason ? <Small>Причина: {h.blockedReason}</Small> : null}
          <Row gap={8}>
            {!h.verified && !h.blocked ? <Button small title="Одобрить" style={{ flex: 1 }} onPress={() => act(() => api.adminApprove(h.id), `${h.fullName} одобрен`)} /> : null}
            {h.blocked
              ? <Button small type="secondary" title="Разблокировать" style={{ flex: 1 }} onPress={() => act(() => api.adminUnblock(h.id), `${h.fullName} разблокирован`)} />
              : <Button small type="danger" title="Заблокировать" style={{ flex: 1 }} onPress={() => act(() => api.adminBlock(h.id, h.reports >= 3 ? `${h.reports} жалоб от туристов` : undefined), `${h.fullName} заблокирован: анкеты скрыты, создавать новые нельзя`)} />}
          </Row>
        </Card>
      )))}

      {tab === 'reports' && (reports.loading ? <Loading /> : (reports.data ?? []).length === 0 ? <Small>Жалоб нет</Small> : reports.data!.map((r) => (
        <Card key={r.id} style={{ gap: 4 }}>
          <Row style={{ justifyContent: 'space-between' }}><Label>{r.hostName}</Label><Badge tone="danger" label={REASON[r.reason] ?? r.reason} /></Row>
          <Small>от {r.reporterName}{r.experienceTitle ? ` · «${r.experienceTitle}»` : ''}</Small>
          {r.comment ? <Small>«{r.comment}»</Small> : null}
          <Caption>{formatDate(r.createdAt)}</Caption>
        </Card>
      )))}

      {tab === 'pending' && (pending.loading ? <Loading /> : (pending.data ?? []).length === 0 ? <Small>Все проверены</Small> : pending.data!.map((u) => (
        <Card key={u.id} style={{ gap: 8 }}>
          <Label>{u.fullName}</Label>
          <Small>{u.role === 'GUIDE' ? 'Гид' : 'Хозяин'} · {u.email} · {u.phone ?? 'телефон не указан'}</Small>
          <Button small title="Одобрить" onPress={() => act(() => api.adminApprove(u.id), `${u.fullName} одобрен — может публиковать анкеты`)} />
        </Card>
      )))}

      {tab === 'parks' && (issues.loading ? <Loading /> : (issues.data ?? []).length === 0 ? <Small>Жалоб из парков нет</Small> : issues.data!.map((i) => (
        <Card key={i.id} style={{ gap: 6 }}>
          <Row style={{ justifyContent: 'space-between' }}><Label>{ISSUE[i.type] ?? i.type}</Label><Badge tone={i.status === 'RESOLVED' ? 'success' : 'warning'} label={i.status === 'RESOLVED' ? 'решено' : 'новая'} /></Row>
          {i.comment ? <Small>{i.comment}</Small> : null}
          <Caption>{formatDate(i.createdAt)}</Caption>
          {i.status !== 'RESOLVED' ? <Button small type="secondary" title="Отметить решённой" onPress={() => act(() => api.adminResolveIssue(i.id), 'Отмечено как решённое')} /> : null}
        </Card>
      )))}

      {tab === 'reviews' && (reviews.loading ? <Loading /> : (reviews.data ?? []).length === 0 ? <Small>Отзывов пока нет</Small> : reviews.data!.map((r) => (
        <Card key={r.id} style={{ gap: 6, opacity: r.hidden ? 0.6 : 1 }}>
          <Row style={{ justifyContent: 'space-between' }}><Label>{'★'.repeat(r.rating)}{'☆'.repeat(5 - r.rating)}</Label>{r.hidden ? <Badge tone="ink" label="скрыт" /> : null}</Row>
          <Small>{r.authorName} → «{r.experienceTitle}»</Small>
          {r.text ? <Small>«{r.text}»</Small> : null}
          <Button small type={r.hidden ? 'secondary' : 'danger'} title={r.hidden ? 'Показать снова' : 'Скрыть отзыв'}
            onPress={() => act(() => api.adminHideReview(r.id, !r.hidden), r.hidden ? 'Отзыв снова виден' : 'Отзыв скрыт, рейтинг пересчитан')} />
        </Card>
      )))}

      {tab === 'stats' && (stats.loading || !stats.data ? <Loading /> : (
        <>
          <Row gap={10}>
            <StatCard n={stats.data.tourists} label="туристов" />
            <StatCard n={stats.data.guests} label="гостей на ужинах и турах" />
          </Row>
          <Row gap={10}>
            <StatCard n={stats.data.hosts} label="семей и гидов" />
            <StatCard n={formatKzt(stats.data.gmvTiyn)} label="потрачено туристами" />
          </Row>
          <Card style={{ gap: 8 }}>
            <Label>Туристы по языку</Label>
            {stats.data.touristsByLanguage.map((x) => <Bar key={x.key} label={LANG_NAME[x.key] ?? x.key} value={x.value} max={Math.max(...stats.data!.touristsByLanguage.map((y) => y.value))} />)}
          </Card>
          <Card style={{ gap: 8 }}>
            <Label>Гости по городам</Label>
            {stats.data.guestsByCity.length === 0 ? <Small>Пока нет</Small> : stats.data.guestsByCity.map((x) => <Bar key={x.key} label={x.key} value={x.value} max={Math.max(...stats.data!.guestsByCity.map((y) => y.value))} />)}
          </Card>
          <Card style={{ gap: 10 }}>
            <Label>Нацпарки: загруженность и проблемы</Label>
            {stats.data.parks.map((p) => (
              <View key={p.name} style={{ gap: 2 }}>
                <Row style={{ justifyContent: 'space-between' }}><Small color="#16202B">{p.name}</Small><Small>сейчас {p.loadNow ?? '—'}/100 · в среднем {p.loadAvg7d ?? '—'}</Small></Row>
                <Caption>отметок за 30 дн: {p.checkins30d} · открытых жалоб: {p.issuesOpen} · мусор: {p.trash} · туалеты: {p.toilet}</Caption>
              </View>
            ))}
          </Card>
          <Caption>Данные обезличены. Помогают акимату решать, где поставить урны и туалеты, когда добавить автобусы и куда направлять туристов.</Caption>
        </>
      ))}

      {tab === 'payouts' && (payouts.loading ? <Loading /> : (payouts.data ?? []).length === 0 ? <Small>Нет выплат к переводу</Small> : payouts.data!.map((p) => (
        <Card key={p.id} style={{ gap: 6 }}>
          <Row style={{ justifyContent: 'space-between' }}><H3>{formatKzt(p.hostAmountTiyn)}</H3><Small>комиссия {formatKzt(p.commissionTiyn)}</Small></Row>
          <Caption>Бронь {p.bookingId.slice(0, 8)}</Caption>
          <Button small title="Перевёл хозяину" onPress={() => act(() => api.adminMarkPaid(p.id), 'Выплата отмечена')} />
        </Card>
      )))}
    </Screen>
  );
}

function Stat({ n, label }: { n?: number; label: string }) {
  return (
    <View style={{ flex: 1 }}>
      <H1 color="#fff">{n ?? '—'}</H1>
      <Caption color="#EAF6FD">{label}</Caption>
    </View>
  );
}

const LANG_NAME: Record<string, string> = { zh: '中文 Китай', en: 'English', ru: 'Русский', kk: 'Қазақша' };

function StatCard({ n, label }: { n: number | string; label: string }) {
  return (
    <Card style={{ flex: 1, gap: 2 }}>
      <H3>{n}</H3>
      <Caption>{label}</Caption>
    </Card>
  );
}

function Bar({ label, value, max }: { label: string; value: number; max: number }) {
  return (
    <View style={{ gap: 3 }}>
      <Row style={{ justifyContent: 'space-between' }}><Small>{label}</Small><Small>{value}</Small></Row>
      <View style={{ height: 8, borderRadius: 4, backgroundColor: '#E6F3FC' }}>
        <View style={{ height: 8, borderRadius: 4, width: `${Math.max(4, (value / Math.max(1, max)) * 100)}%`, backgroundColor: '#3D9BE0' }} />
      </View>
    </View>
  );
}
